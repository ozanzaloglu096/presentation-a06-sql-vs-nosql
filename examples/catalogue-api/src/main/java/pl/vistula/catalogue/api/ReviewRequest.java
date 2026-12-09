package pl.vistula.catalogue.api;

import jakarta.validation.constraints.*;

public record ReviewRequest(
        @NotBlank(message = "author is required") @Size(max = 60) String author,
        @NotNull(message = "rating is required") @Min(value = 1, message = "rating must be 1-5") @Max(value = 5, message = "rating must be 1-5") Integer rating,
        @Size(max = 500, message = "comment must be at most 500 characters") String comment) {
}
