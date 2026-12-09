package pl.vistula.catalogue.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Product aggregate as seen by the application.
 * attributes = flexible key/value specification (e.g. "colour", "pages").
 * In MongoDB they are a natural sub-document; in PostgreSQL they are stored in a JSONB column.
 */
public record Product(
        String id,
        String name,
        String description,
        BigDecimal price,
        int stock,
        Category category,
        List<String> tags,
        Map<String, Object> attributes,
        List<Review> reviews,
        Instant createdAt,
        Instant updatedAt) {

    public double averageRating() {
        if (reviews == null || reviews.isEmpty()) return 0.0;
        return reviews.stream().mapToInt(Review::rating).average().orElse(0.0);
    }
}
