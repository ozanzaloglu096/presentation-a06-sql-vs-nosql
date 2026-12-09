package pl.vistula.catalogue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Product catalogue REST API.
 * The same HTTP contract is served by two interchangeable persistence adapters:
 *  - profile "sql"   -> PostgreSQL (normalised tables, JOINs, foreign keys, Flyway migrations)
 *  - profile "mongo" -> MongoDB    (one document per product, embedded category and reviews)
 */
@SpringBootApplication
public class CatalogueApplication {
    public static void main(String[] args) {
        SpringApplication.run(CatalogueApplication.class, args);
    }
}
