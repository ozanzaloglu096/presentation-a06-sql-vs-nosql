package pl.vistula.catalogue.domain;

import java.math.BigDecimal;

/** Optional filters for listing products. Every field may be null. */
public record ProductFilter(String categoryId, BigDecimal minPrice, BigDecimal maxPrice, String tag, String q) {
    public static ProductFilter none() { return new ProductFilter(null, null, null, null, null); }
}
