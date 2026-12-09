package pl.vistula.catalogue.api;

import pl.vistula.catalogue.domain.Category;
import pl.vistula.catalogue.domain.Product;
import pl.vistula.catalogue.domain.Review;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Output DTO. Identical JSON for both persistence adapters - this is the shared API contract. */
public record ProductResponse(
        String id, String name, String description, BigDecimal price, int stock,
        Category category, List<String> tags, Map<String, Object> attributes,
        List<Review> reviews, double averageRating, Instant createdAt, Instant updatedAt) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.id(), p.name(), p.description(), p.price(), p.stock(),
                p.category(), p.tags(), p.attributes(), p.reviews(),
                Math.round(p.averageRating() * 100.0) / 100.0, p.createdAt(), p.updatedAt());
    }
}
