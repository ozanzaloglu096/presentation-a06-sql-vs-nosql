package pl.vistula.catalogue.domain;

import java.time.Instant;

/** A customer review. 1:N with product. SQL: table "reviews" with FK. MongoDB: array embedded in the product document. */
public record Review(String author, int rating, String comment, Instant createdAt) {}
