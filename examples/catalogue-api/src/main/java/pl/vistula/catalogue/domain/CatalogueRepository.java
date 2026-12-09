package pl.vistula.catalogue.domain;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port. The service layer depends only on this interface.
 * Two adapters implement it: SqlCatalogueRepository (PostgreSQL) and MongoCatalogueRepository (MongoDB).
 * Swapping the adapter does not change the REST API.
 */
public interface CatalogueRepository {
    List<Category> findAllCategories();
    Optional<Category> findCategory(String id);

    List<Product> findProducts(ProductFilter filter);
    Optional<Product> findProduct(String id);
    Product insertProduct(Product product);
    Product updateProduct(Product product);
    boolean deleteProduct(String id);

    Product addReview(String productId, Review review);
    List<CategoryStats> categoryStats();

    /** Which storage engine is active, shown in the UI and in /api/info. */
    String engine();
}
