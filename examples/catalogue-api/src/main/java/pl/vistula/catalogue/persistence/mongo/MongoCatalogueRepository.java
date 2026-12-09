package pl.vistula.catalogue.persistence.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.*;
import com.mongodb.client.result.DeleteResult;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.Decimal128;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Repository;
import pl.vistula.catalogue.domain.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Document adapter (MongoDB) written against the driver's Document API so the stored shape is explicit.
 *
 * One product = one document:
 * { _id, name, description, price (Decimal128), stock,
 *   category: { _id, name },            <- embedded snapshot (denormalised)
 *   tags: [ ... ],                       <- array, multikey index
 *   attributes: { ...flexible... },      <- schema-flexible sub-document
 *   reviews: [ { author, rating, comment, createdAt } ],  <- embedded 1:N
 *   createdAt, updatedAt }
 * Categories live in their own small collection, referenced by _id.
 */
@Repository
@Profile("mongo")
public class MongoCatalogueRepository implements CatalogueRepository {

    private final MongoCollection<Document> products;
    private final MongoCollection<Document> categories;

    public MongoCatalogueRepository(MongoTemplate template) {
        this.products = template.getCollection("products");
        this.categories = template.getCollection("categories");
    }

    @Override
    public String engine() { return "mongodb"; }

    @Override
    public List<Category> findAllCategories() {
        List<Category> result = new ArrayList<>();
        categories.find().sort(Sorts.ascending("name")).forEach(d -> result.add(toCategory(d)));
        return result;
    }

    @Override
    public Optional<Category> findCategory(String id) {
        return Optional.ofNullable(categories.find(Filters.eq("_id", id)).first()).map(this::toCategory);
    }

    @Override
    public List<Product> findProducts(ProductFilter f) {
        List<Bson> conditions = new ArrayList<>();
        if (f.categoryId() != null) conditions.add(Filters.eq("category._id", f.categoryId()));
        if (f.minPrice() != null) conditions.add(Filters.gte("price", new Decimal128(f.minPrice())));
        if (f.maxPrice() != null) conditions.add(Filters.lte("price", new Decimal128(f.maxPrice())));
        if (f.tag() != null) conditions.add(Filters.eq("tags", f.tag().toLowerCase(Locale.ROOT)));   // matches inside the array
        if (f.q() != null && !f.q().isBlank()) {
            Pattern p = Pattern.compile(Pattern.quote(f.q().trim()), Pattern.CASE_INSENSITIVE);
            conditions.add(Filters.or(Filters.regex("name", p), Filters.regex("description", p)));
        }
        Bson query = conditions.isEmpty() ? new Document() : Filters.and(conditions);
        List<Product> result = new ArrayList<>();
        products.find(query).sort(Sorts.ascending("name")).forEach(d -> result.add(toProduct(d)));
        return result;
    }

    @Override
    public Optional<Product> findProduct(String id) {
        return Optional.ofNullable(products.find(Filters.eq("_id", id)).first()).map(this::toProduct);
    }

    @Override
    public Product insertProduct(Product p) {
        products.insertOne(toDocument(p));          // single-document write: atomic without a transaction
        return findProduct(p.id()).orElseThrow();
    }

    @Override
    public Product updateProduct(Product p) {
        products.replaceOne(Filters.eq("_id", p.id()), toDocument(p));
        return findProduct(p.id()).orElseThrow();
    }

    @Override
    public boolean deleteProduct(String id) {
        DeleteResult r = products.deleteOne(Filters.eq("_id", id));   // reviews disappear with the document
        return r.getDeletedCount() == 1;
    }

    @Override
    public Product addReview(String productId, Review r) {
        // $push appends to the embedded array in one atomic update - no second table, no JOIN.
        Document updated = products.findOneAndUpdate(Filters.eq("_id", productId),
                Updates.combine(Updates.push("reviews", toDocument(r)), Updates.currentDate("updatedAt")),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (updated == null) throw new NotFoundException("Product", productId);
        return toProduct(updated);
    }

    @Override
    public List<CategoryStats> categoryStats() {
        // Equivalent of: SELECT category, COUNT(*), AVG(price), SUM(stock) ... GROUP BY category
        Map<String, CategoryStats> byId = new LinkedHashMap<>();
        products.aggregate(List.of(
                Aggregates.group("$category._id",
                        Accumulators.first("categoryName", "$category.name"),
                        Accumulators.sum("productCount", 1),
                        Accumulators.avg("averagePrice", "$price"),
                        Accumulators.sum("totalStock", "$stock"))
        )).forEach(d -> {
            Object avg = d.get("averagePrice");
            BigDecimal avgPrice = avg instanceof Decimal128 dec ? dec.bigDecimalValue() : new BigDecimal(String.valueOf(avg));
            byId.put(d.getString("_id"), new CategoryStats(d.getString("_id"), d.getString("categoryName"),
                    ((Number) d.get("productCount")).longValue(), avgPrice.setScale(2, RoundingMode.HALF_UP),
                    ((Number) d.get("totalStock")).longValue()));
        });
        // Categories without products (LEFT JOIN behaviour in SQL) must be added by the application.
        List<CategoryStats> result = new ArrayList<>();
        for (Category c : findAllCategories()) {
            result.add(byId.getOrDefault(c.id(), new CategoryStats(c.id(), c.name(), 0, BigDecimal.ZERO.setScale(2), 0)));
        }
        return result;
    }

    // ---- mapping ----------------------------------------------------------------------------

    private Document toDocument(Product p) {
        return new Document("_id", p.id())
                .append("name", p.name())
                .append("description", p.description())
                .append("price", new Decimal128(p.price().setScale(2, RoundingMode.HALF_UP)))
                .append("stock", p.stock())
                .append("category", new Document("_id", p.category().id()).append("name", p.category().name()))
                .append("tags", p.tags())
                .append("attributes", new Document(p.attributes()))
                .append("reviews", p.reviews().stream().map(this::toDocument).toList())
                .append("createdAt", Date.from(p.createdAt()))
                .append("updatedAt", Date.from(p.updatedAt()));
    }

    private Document toDocument(Review r) {
        return new Document("author", r.author()).append("rating", r.rating())
                .append("comment", r.comment()).append("createdAt", Date.from(r.createdAt()));
    }

    @SuppressWarnings("unchecked")
    private Product toProduct(Document d) {
        Document cat = d.get("category", Document.class);
        Category category = findCategory(cat.getString("_id"))
                .orElse(new Category(cat.getString("_id"), cat.getString("name"), null));
        List<Review> reviews = new ArrayList<>();
        for (Document r : (List<Document>) d.getOrDefault("reviews", List.of())) {
            reviews.add(new Review(r.getString("author"), r.getInteger("rating"), r.getString("comment"),
                    r.getDate("createdAt").toInstant()));
        }
        Document attrs = d.get("attributes", Document.class);
        return new Product(d.getString("_id"), d.getString("name"), d.getString("description"),
                d.get("price", Decimal128.class).bigDecimalValue(), d.getInteger("stock"), category,
                new ArrayList<>(d.getList("tags", String.class, List.of())),
                attrs == null ? Map.of() : new LinkedHashMap<>(attrs), reviews,
                d.getDate("createdAt").toInstant(), d.getDate("updatedAt").toInstant());
    }

    private Category toCategory(Document d) {
        return new Category(d.getString("_id"), d.getString("name"), d.getString("description"));
    }
}
