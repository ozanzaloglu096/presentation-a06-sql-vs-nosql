package pl.vistula.catalogue.domain;

/** A product category. In SQL it is its own table; in MongoDB it is a separate small collection and a snapshot is embedded in each product. */
public record Category(String id, String name, String description) {}
