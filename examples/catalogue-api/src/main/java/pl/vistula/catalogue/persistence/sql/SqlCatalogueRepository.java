package pl.vistula.catalogue.persistence.sql;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import pl.vistula.catalogue.domain.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;

/**
 * Relational adapter (PostgreSQL) written with plain SQL via NamedParameterJdbcTemplate,
 * so every query is visible: JOIN for the category, separate tables for tags and reviews,
 * GROUP BY for statistics, and transactions for multi-table writes.
 */
@Repository
@Profile("sql")
public class SqlCatalogueRepository implements CatalogueRepository {

    private static final String PRODUCT_SELECT = """
            SELECT p.id, p.name, p.description, p.price, p.stock, p.attributes::text AS attributes,
                   p.created_at, p.updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM products p
            JOIN categories c ON c.id = p.category_id
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper json;

    public SqlCatalogueRepository(NamedParameterJdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public String engine() { return "postgresql"; }

    @Override
    public List<Category> findAllCategories() {
        return jdbc.query("SELECT id, name, description FROM categories ORDER BY name",
                (rs, i) -> new Category(rs.getString("id"), rs.getString("name"), rs.getString("description")));
    }

    @Override
    public Optional<Category> findCategory(String id) {
        return jdbc.query("SELECT id, name, description FROM categories WHERE id = :id", Map.of("id", id),
                        (rs, i) -> new Category(rs.getString("id"), rs.getString("name"), rs.getString("description")))
                .stream().findFirst();
    }

    @Override
    public List<Product> findProducts(ProductFilter f) {
        StringBuilder sql = new StringBuilder(PRODUCT_SELECT).append(" WHERE 1=1");
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (f.categoryId() != null) { sql.append(" AND p.category_id = :categoryId"); params.addValue("categoryId", f.categoryId()); }
        if (f.minPrice() != null)   { sql.append(" AND p.price >= :minPrice");       params.addValue("minPrice", f.minPrice()); }
        if (f.maxPrice() != null)   { sql.append(" AND p.price <= :maxPrice");       params.addValue("maxPrice", f.maxPrice()); }
        if (f.tag() != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM product_tags t WHERE t.product_id = p.id AND t.tag = :tag)");
            params.addValue("tag", f.tag().toLowerCase(Locale.ROOT));
        }
        if (f.q() != null && !f.q().isBlank()) {
            sql.append(" AND (p.name ILIKE :q OR p.description ILIKE :q)");
            params.addValue("q", "%" + f.q().trim() + "%");
        }
        sql.append(" ORDER BY p.name");
        List<Row> rows = jdbc.query(sql.toString(), params, this::mapRow);
        return assemble(rows);
    }

    @Override
    public Optional<Product> findProduct(String id) {
        List<Row> rows = jdbc.query(PRODUCT_SELECT + " WHERE p.id = :id", Map.of("id", id), this::mapRow);
        return assemble(rows).stream().findFirst();
    }

    @Override
    @Transactional
    public Product insertProduct(Product p) {
        jdbc.update("""
                INSERT INTO products (id, name, description, price, stock, category_id, attributes, created_at, updated_at)
                VALUES (:id, :name, :description, :price, :stock, :categoryId, CAST(:attributes AS jsonb), :createdAt, :updatedAt)
                """, productParams(p));
        replaceTags(p.id(), p.tags());
        return findProduct(p.id()).orElseThrow();
    }

    @Override
    @Transactional
    public Product updateProduct(Product p) {
        jdbc.update("""
                UPDATE products SET name = :name, description = :description, price = :price, stock = :stock,
                       category_id = :categoryId, attributes = CAST(:attributes AS jsonb), updated_at = :updatedAt
                WHERE id = :id
                """, productParams(p));
        replaceTags(p.id(), p.tags());
        return findProduct(p.id()).orElseThrow();
    }

    @Override
    @Transactional
    public boolean deleteProduct(String id) {
        // product_tags and reviews are removed by ON DELETE CASCADE
        return jdbc.update("DELETE FROM products WHERE id = :id", Map.of("id", id)) == 1;
    }

    @Override
    @Transactional
    public Product addReview(String productId, Review r) {
        jdbc.update("""
                INSERT INTO reviews (product_id, author, rating, comment, created_at)
                VALUES (:productId, :author, :rating, :comment, :createdAt)
                """, new MapSqlParameterSource()
                .addValue("productId", productId).addValue("author", r.author()).addValue("rating", r.rating())
                .addValue("comment", r.comment()).addValue("createdAt", Timestamp.from(r.createdAt())));
        return findProduct(productId).orElseThrow(() -> new NotFoundException("Product", productId));
    }

    @Override
    public List<CategoryStats> categoryStats() {
        return jdbc.query("""
                SELECT c.id, c.name, COUNT(p.id) AS product_count,
                       COALESCE(ROUND(AVG(p.price), 2), 0) AS avg_price,
                       COALESCE(SUM(p.stock), 0) AS total_stock
                FROM categories c
                LEFT JOIN products p ON p.category_id = c.id
                GROUP BY c.id, c.name
                ORDER BY c.name
                """, (rs, i) -> new CategoryStats(rs.getString("id"), rs.getString("name"),
                rs.getLong("product_count"), rs.getBigDecimal("avg_price"), rs.getLong("total_stock")));
    }

    // ---- helpers ---------------------------------------------------------------------------

    private record Row(String id, String name, String description, java.math.BigDecimal price, int stock,
                       String attributes, java.time.Instant createdAt, java.time.Instant updatedAt, Category category) {}

    private Row mapRow(ResultSet rs, int i) throws SQLException {
        return new Row(rs.getString("id"), rs.getString("name"), rs.getString("description"), rs.getBigDecimal("price"),
                rs.getInt("stock"), rs.getString("attributes"), rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant(),
                new Category(rs.getString("category_id"), rs.getString("category_name"), rs.getString("category_description")));
    }

    /**
     * Loads tags and reviews for ALL listed products with two extra queries (WHERE product_id IN (...)),
     * instead of two queries per product. This avoids the classic N+1 query problem.
     */
    private List<Product> assemble(List<Row> rows) {
        if (rows.isEmpty()) return List.of();
        List<String> ids = rows.stream().map(Row::id).toList();
        Map<String, List<String>> tags = new HashMap<>();
        jdbc.query("SELECT product_id, tag FROM product_tags WHERE product_id IN (:ids) ORDER BY tag", Map.of("ids", ids),
                rs -> { tags.computeIfAbsent(rs.getString("product_id"), k -> new ArrayList<>()).add(rs.getString("tag")); });
        Map<String, List<Review>> reviews = new HashMap<>();
        jdbc.query("SELECT product_id, author, rating, comment, created_at FROM reviews WHERE product_id IN (:ids) ORDER BY id",
                Map.of("ids", ids), rs -> {
                    reviews.computeIfAbsent(rs.getString("product_id"), k -> new ArrayList<>()).add(new Review(
                            rs.getString("author"), rs.getInt("rating"), rs.getString("comment"), rs.getTimestamp("created_at").toInstant()));
                });
        return rows.stream().map(r -> new Product(r.id(), r.name(), r.description(), r.price(), r.stock(), r.category(),
                tags.getOrDefault(r.id(), List.of()), readAttributes(r.attributes()),
                reviews.getOrDefault(r.id(), List.of()), r.createdAt(), r.updatedAt())).toList();
    }

    private void replaceTags(String productId, List<String> tags) {
        jdbc.update("DELETE FROM product_tags WHERE product_id = :id", Map.of("id", productId));
        for (String tag : tags) {
            jdbc.update("INSERT INTO product_tags (product_id, tag) VALUES (:id, :tag)", Map.of("id", productId, "tag", tag));
        }
    }

    private MapSqlParameterSource productParams(Product p) {
        return new MapSqlParameterSource()
                .addValue("id", p.id()).addValue("name", p.name()).addValue("description", p.description())
                .addValue("price", p.price()).addValue("stock", p.stock()).addValue("categoryId", p.category().id())
                .addValue("attributes", writeAttributes(p.attributes()))
                .addValue("createdAt", Timestamp.from(p.createdAt())).addValue("updatedAt", Timestamp.from(p.updatedAt()));
    }

    private Map<String, Object> readAttributes(String text) {
        try {
            return text == null ? Map.of() : json.readValue(text, new TypeReference<LinkedHashMap<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Corrupt attributes JSON", e);
        }
    }

    private String writeAttributes(Map<String, Object> attributes) {
        try {
            return json.writeValueAsString(attributes == null ? Map.of() : attributes);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("attributes are not serialisable", e);
        }
    }
}
