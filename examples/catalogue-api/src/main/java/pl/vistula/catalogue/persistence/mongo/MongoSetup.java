package pl.vistula.catalogue.persistence.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * MongoDB has no schema migrations: indexes and (optionally) a JSON-schema validator are created by the application.
 * The same demo data as the SQL migration V2 is inserted when the database is empty.
 */
@Component
@Profile("mongo")
public class MongoSetup implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MongoSetup.class);
    private final MongoTemplate template;

    public MongoSetup(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public void run(ApplicationArguments args) {
        MongoCollection<Document> products = template.getCollection("products");
        products.createIndex(Indexes.ascending("category._id"));
        products.createIndex(Indexes.ascending("price"));
        products.createIndex(Indexes.ascending("tags"));            // multikey index over the array
        template.getCollection("categories").createIndex(Indexes.ascending("name"), new IndexOptions().unique(true));

        if (template.getCollection("categories").countDocuments() > 0) return;
        log.info("Seeding MongoDB demo data");
        template.getCollection("categories").insertMany(List.of(
                new Document("_id", "books").append("name", "Books").append("description", "Printed and electronic books"),
                new Document("_id", "electronics").append("name", "Electronics").append("description", "Gadgets and accessories"),
                new Document("_id", "stationery").append("name", "Stationery").append("description", "Notebooks, pens and office supplies")));
        Date now = new Date();
        products.insertMany(List.of(
                product("p-001", "Designing Data-Intensive Applications", "Classic book about data systems", "189.00", 12, "books", "Books",
                        List.of("bestseller", "databases"), new Document("author", "Martin Kleppmann").append("pages", 616).append("format", "paperback"),
                        List.of(review("demo-user-1", 5, "Best book on the topic", now), review("demo-user-2", 4, "Dense but worth it", now)), now),
                product("p-002", "MongoDB: The Definitive Guide", "Introduction to document databases", "149.90", 7, "books", "Books",
                        List.of("databases", "nosql"), new Document("author", "Shannon Bradshaw").append("pages", 514).append("format", "paperback"), List.of(), now),
                product("p-003", "Wireless Mouse M2", "Quiet ergonomic mouse", "79.99", 40, "electronics", "Electronics",
                        List.of("office", "wireless"), new Document("colour", "black").append("connectivity", "bluetooth").append("batteryMonths", 18),
                        List.of(review("demo-user-3", 4, "Comfortable", now)), now),
                product("p-004", "USB-C Hub 7-in-1", "HDMI, 3x USB-A, SD, PD charging", "129.00", 0, "electronics", "Electronics",
                        List.of("office", "usb-c"), new Document("ports", 7).append("hdmi", "4K@30Hz"), List.of(), now),
                product("p-005", "Dotted Notebook A5", "120 pages, 100 gsm paper", "24.50", 120, "stationery", "Stationery",
                        List.of("office", "paper"), new Document("pages", 120).append("paperGsm", 100).append("colour", "navy"), List.of(), now)));
    }

    private static Document product(String id, String name, String desc, String price, int stock, String catId, String catName,
                                    List<String> tags, Document attrs, List<Document> reviews, Date now) {
        return new Document("_id", id).append("name", name).append("description", desc)
                .append("price", new Decimal128(new BigDecimal(price))).append("stock", stock)
                .append("category", new Document("_id", catId).append("name", catName))
                .append("tags", tags).append("attributes", attrs).append("reviews", reviews)
                .append("createdAt", now).append("updatedAt", now);
    }

    private static Document review(String author, int rating, String comment, Date at) {
        return new Document("author", author).append("rating", rating).append("comment", comment).append("createdAt", at);
    }
}
