package pl.vistula.catalogue;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contract suite against a real (embedded) PostgreSQL server, schema created by the Flyway migrations. */
@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration,"
        + "de.flapdoodle.embed.mongo.spring.autoconfigure.EmbeddedMongoAutoConfiguration")
@AutoConfigureMockMvc
@ActiveProfiles("sql")
class SqlAdapterContractTest extends AbstractCatalogueContractTest {

    @TestConfiguration
    static class EmbeddedPostgresConfig {
        @Bean(destroyMethod = "close")
        EmbeddedPostgres embeddedPostgres() throws IOException {
            return EmbeddedPostgres.start();
        }

        @Bean
        DataSource dataSource(EmbeddedPostgres pg) {
            return pg.getPostgresDatabase();
        }
    }

    @Autowired JdbcTemplate jdbc;

    @Test
    void databaseEnforcesConstraintsEvenWithoutTheApplication() {
        // Foreign key: a product cannot reference a missing category.
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO products (id, name, price, stock, category_id, created_at, updated_at)
                VALUES ('x-1', 'Orphan', 1, 1, 'no-such-category', now(), now())"""))
                .hasMessageContaining("foreign key");
        // CHECK constraint: price cannot be negative.
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO products (id, name, price, stock, category_id, created_at, updated_at)
                VALUES ('x-2', 'Negative', -5, 1, 'books', now(), now())"""))
                .hasMessageContaining("check constraint");
        // ON DELETE RESTRICT: a category that still has products cannot be deleted.
        assertThatThrownBy(() -> jdbc.update("DELETE FROM categories WHERE id = 'books'"))
                .hasMessageContaining("foreign key");
    }

    @Test
    void joinQueryReturnsRelatedRows() {
        Integer reviewsOfBooks = jdbc.queryForObject("""
                SELECT COUNT(*) FROM reviews r
                JOIN products p ON p.id = r.product_id
                WHERE p.category_id = 'books'""", Integer.class);
        assertThat(reviewsOfBooks).isGreaterThanOrEqualTo(2);
    }
}
