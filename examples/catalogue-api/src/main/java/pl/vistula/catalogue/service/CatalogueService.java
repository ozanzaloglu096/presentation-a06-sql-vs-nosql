package pl.vistula.catalogue.service;

import org.springframework.stereotype.Service;
import pl.vistula.catalogue.api.ProductRequest;
import pl.vistula.catalogue.api.ReviewRequest;
import pl.vistula.catalogue.domain.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Application service: business rules live here, independent of the database.
 * Note that the application, not the document database, checks that categoryId exists:
 * in SQL a foreign key would also enforce it, in MongoDB nothing would.
 */
@Service
public class CatalogueService {

    private final CatalogueRepository repository;

    public CatalogueService(CatalogueRepository repository) {
        this.repository = repository;
    }

    public List<Product> list(ProductFilter filter) {
        return repository.findProducts(filter);
    }

    public Product get(String id) {
        return repository.findProduct(id).orElseThrow(() -> new NotFoundException("Product", id));
    }

    public Product create(ProductRequest r) {
        Category category = requireCategory(r.categoryId());
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Product p = new Product(UUID.randomUUID().toString(), r.name().trim(), r.description(), r.price(), r.stock(),
                category, normaliseTags(r.tags()), r.attributes() == null ? Map.of() : r.attributes(), List.of(), now, now);
        return repository.insertProduct(p);
    }

    public Product update(String id, ProductRequest r) {
        Product existing = get(id);
        Category category = requireCategory(r.categoryId());
        Product p = new Product(id, r.name().trim(), r.description(), r.price(), r.stock(), category,
                normaliseTags(r.tags()), r.attributes() == null ? Map.of() : r.attributes(), existing.reviews(),
                existing.createdAt(), Instant.now().truncatedTo(ChronoUnit.MILLIS));
        return repository.updateProduct(p);
    }

    public void delete(String id) {
        if (!repository.deleteProduct(id)) throw new NotFoundException("Product", id);
    }

    public Product addReview(String productId, ReviewRequest r) {
        get(productId);
        Review review = new Review(r.author().trim(), r.rating(), r.comment(), Instant.now().truncatedTo(ChronoUnit.MILLIS));
        return repository.addReview(productId, review);
    }

    public List<Category> categories() { return repository.findAllCategories(); }

    public List<CategoryStats> stats() { return repository.categoryStats(); }

    public String engine() { return repository.engine(); }

    private Category requireCategory(String id) {
        return repository.findCategory(id)
                .orElseThrow(() -> new InvalidReferenceException("categoryId", "category '" + id + "' does not exist"));
    }

    private static List<String> normaliseTags(List<String> tags) {
        if (tags == null) return List.of();
        return tags.stream().map(t -> t.trim().toLowerCase(Locale.ROOT)).distinct().sorted().toList();
    }
}
