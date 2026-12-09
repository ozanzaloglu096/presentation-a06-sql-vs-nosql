package pl.vistula.catalogue.domain;

import java.math.BigDecimal;

/** Result of the aggregation query: SQL GROUP BY vs MongoDB aggregation pipeline. */
public record CategoryStats(String categoryId, String categoryName, long productCount, BigDecimal averagePrice, long totalStock) {}
