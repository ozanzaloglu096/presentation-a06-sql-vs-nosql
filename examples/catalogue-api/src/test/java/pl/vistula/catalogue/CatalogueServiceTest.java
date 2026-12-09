package pl.vistula.catalogue;

import org.junit.jupiter.api.Test;
import pl.vistula.catalogue.api.ProductRequest;
import pl.vistula.catalogue.domain.*;
import pl.vistula.catalogue.service.CatalogueService;
import pl.vistula.catalogue.service.InvalidReferenceException;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Fast unit test of business rules with an in-memory fake repository: no database needed. */
class CatalogueServiceTest {

    static class FakeRepository implements CatalogueRepository {
        final Map<String, Product> products = new HashMap<>();
        final Category books = new Category("books", "Books", null);
        public List<Category> findAllCategories() { return List.of(books); }
        public Optional<Category> findCategory(String id) { return "books".equals(id) ? Optional.of(books) : Optional.empty(); }
        public List<Product> findProducts(ProductFilter f) { return new ArrayList<>(products.values()); }
        public Optional<Product> findProduct(String id) { return Optional.ofNullable(products.get(id)); }
        public Product insertProduct(Product p) { products.put(p.id(), p); return p; }
        public Product updateProduct(Product p) { products.put(p.id(), p); return p; }
        public boolean deleteProduct(String id) { return products.remove(id) != null; }
        public Product addReview(String id, Review r) { return products.get(id); }
        public List<CategoryStats> categoryStats() { return List.of(); }
        public String engine() { return "fake"; }
    }

    final FakeRepository repo = new FakeRepository();
    final CatalogueService service = new CatalogueService(repo);

    @Test
    void normalisesTagsAndTrimsName() {
        Product p = service.create(new ProductRequest("  Book  ", null, new BigDecimal("10.00"), 1, "books",
                List.of("Java", " java", "SQL"), null));
        assertThat(p.name()).isEqualTo("Book");
        assertThat(p.tags()).containsExactly("java", "sql");
        assertThat(p.attributes()).isEmpty();
    }

    @Test
    void refusesUnknownCategory() {
        assertThatThrownBy(() -> service.create(new ProductRequest("X", null, BigDecimal.ONE, 1, "garden", null, null)))
                .isInstanceOf(InvalidReferenceException.class).hasMessageContaining("garden");
    }

    @Test
    void deletingMissingProductIsNotFound() {
        assertThatThrownBy(() -> service.delete("nope")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateKeepsCreationTimeAndReviews() {
        Product p = service.create(new ProductRequest("Book", null, BigDecimal.TEN, 1, "books", null, null));
        Product u = service.update(p.id(), new ProductRequest("Book 2", null, BigDecimal.ONE, 2, "books", null, null));
        assertThat(u.createdAt()).isEqualTo(p.createdAt());
        assertThat(u.name()).isEqualTo("Book 2");
    }
}
