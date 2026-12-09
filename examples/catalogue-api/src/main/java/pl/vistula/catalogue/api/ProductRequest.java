package pl.vistula.catalogue.api;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Input DTO for POST/PUT /api/products. Bean Validation rules give 400 Bad Request with field messages. */
public record ProductRequest(
        @NotBlank(message = "name is required")
        @Size(max = 120, message = "name must be at most 120 characters")
        String name,

        @Size(max = 1000, message = "description must be at most 1000 characters")
        String description,

        @NotNull(message = "price is required")
        @DecimalMin(value = "0.00", message = "price must not be negative")
        @Digits(integer = 8, fraction = 2, message = "price must have at most 2 decimal places")
        BigDecimal price,

        @NotNull(message = "stock is required")
        @Min(value = 0, message = "stock must not be negative")
        Integer stock,

        @NotBlank(message = "categoryId is required")
        String categoryId,

        @Size(max = 10, message = "at most 10 tags")
        List<@NotBlank(message = "tags must not be blank") String> tags,

        Map<String, Object> attributes) {
}
