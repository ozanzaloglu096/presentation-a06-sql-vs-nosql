package pl.vistula.catalogue;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** Same contract suite against a real embedded MongoDB server (downloaded by Flapdoodle on first run). */
@SpringBootTest(properties = {
        "de.flapdoodle.mongodb.embedded.version=7.0.14",
        "spring.data.mongodb.uri=",
        "spring.data.mongodb.database=catalogue-test"
})
@AutoConfigureMockMvc
@ActiveProfiles("mongo")
class MongoAdapterContractTest extends AbstractCatalogueContractTest {

    @Autowired MongoTemplate mongo;

    @Test
    void productIsStoredAsOneDocumentWithEmbeddedReviews() {
        Document raw = mongo.getCollection("products").find(new Document("_id", "p-001")).first();
        assertThat(raw).isNotNull();
        assertThat(raw.get("category", Document.class).getString("name")).isEqualTo("Books");
        assertThat(raw.getList("reviews", Document.class)).hasSize(2);
        assertThat(raw.get("attributes", Document.class).getInteger("pages")).isEqualTo(616);
    }

    @Test
    void databaseItselfDoesNotEnforceReferences() {
        // Without a validator MongoDB accepts a dangling category reference - integrity is the application's job.
        mongo.getCollection("products").insertOne(new Document("_id", "orphan").append("name", "Orphan")
                .append("category", new Document("_id", "no-such-category")));
        assertThat(mongo.getCollection("products").countDocuments(new Document("_id", "orphan"))).isEqualTo(1);
        mongo.getCollection("products").deleteOne(new Document("_id", "orphan"));
    }
}
