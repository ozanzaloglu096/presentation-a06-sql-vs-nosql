package pl.vistula.catalogue.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pl.vistula.catalogue.domain.CategoryStats;
import pl.vistula.catalogue.domain.ProductFilter;
import pl.vistula.catalogue.service.CatalogueService;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * REST contract (identical for both adapters):
 *  GET    /api/products?categoryId=&minPrice=&maxPrice=&tag=&q=   200
 *  GET    /api/products/{id}                                      200 / 404
 *  POST   /api/products                                           201 + Location / 400
 *  PUT    /api/products/{id}                                      200 / 400 / 404
 *  DELETE /api/products/{id}                                      204 / 404
 *  POST   /api/products/{id}/reviews                              201 / 400 / 404
 *  GET    /api/categories, GET /api/stats/categories, GET /api/info
 */
@RestController
@RequestMapping("/api")
public class ProductController {

    private final CatalogueService service;

    public ProductController(CatalogueService service) {
        this.service = service;
    }

    @GetMapping("/products")
    public List<ProductResponse> list(@RequestParam(required = false) String categoryId,
                                      @RequestParam(required = false) BigDecimal minPrice,
                                      @RequestParam(required = false) BigDecimal maxPrice,
                                      @RequestParam(required = false) String tag,
                                      @RequestParam(required = false) String q) {
        return service.list(new ProductFilter(categoryId, minPrice, maxPrice, tag, q))
                .stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/products/{id}")
    public ProductResponse get(@PathVariable String id) {
        return ProductResponse.from(service.get(id));
    }

    @PostMapping("/products")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = ProductResponse.from(service.create(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/products/{id}")
    public ProductResponse update(@PathVariable String id, @Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(service.update(id, request));
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    @PostMapping("/products/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse addReview(@PathVariable String id, @Valid @RequestBody ReviewRequest request) {
        return ProductResponse.from(service.addReview(id, request));
    }

    @GetMapping("/categories")
    public Object categories() {
        return service.categories();
    }

    @GetMapping("/stats/categories")
    public List<CategoryStats> stats() {
        return service.stats();
    }

    @GetMapping("/info")
    public Map<String, String> info() {
        return Map.of("engine", service.engine(), "app", "catalogue-api", "version", "1.0.0");
    }
}
