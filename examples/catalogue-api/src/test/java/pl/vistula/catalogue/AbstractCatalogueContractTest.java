package pl.vistula.catalogue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * One shared API contract test suite. It runs unchanged against BOTH persistence adapters
 * (see SqlAdapterContractTest and MongoAdapterContractTest). If a test passes for one database
 * and fails for the other, the adapters are not interchangeable.
 */
abstract class AbstractCatalogueContractTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    static final String VALID = """
            {"name":"Test Lamp","description":"Desk lamp","price":59.90,"stock":3,"categoryId":"electronics",
             "tags":["Office","LED","office"],"attributes":{"watts":7,"colour":"white"}}
            """;

    @Test
    void listsSeededProductsSortedByName() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$[0].name", is("Designing Data-Intensive Applications")));
    }

    @Test
    void filtersByCategoryPriceAndTag() throws Exception {
        mvc.perform(get("/api/products").param("categoryId", "books"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].category.id", everyItem(is("books"))));
        mvc.perform(get("/api/products").param("minPrice", "100").param("maxPrice", "150"))
                .andExpect(jsonPath("$[*].id", hasItems("p-002", "p-004"))).andExpect(jsonPath("$[*].id", not(hasItem("p-001"))));
        mvc.perform(get("/api/products").param("tag", "nosql"))
                .andExpect(jsonPath("$.length()", is(1))).andExpect(jsonPath("$[0].id", is("p-002")));
    }

    @Test
    void returnsEmbeddedOrJoinedRelationsInTheSameShape() throws Exception {
        mvc.perform(get("/api/products/p-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category.name", is("Books")))
                .andExpect(jsonPath("$.reviews.length()", is(2)))
                .andExpect(jsonPath("$.averageRating", is(4.5)))
                .andExpect(jsonPath("$.attributes.pages", is(616)));
    }

    @Test
    void fullCrudLifecycle() throws Exception {
        String body = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/products/")))
                .andExpect(jsonPath("$.tags", contains("led", "office")))       // normalised + deduplicated
                .andExpect(jsonPath("$.attributes.watts", is(7)))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(body).get("id").asText();

        mvc.perform(put("/api/products/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID.replace("59.90", "49.90").replace("\"stock\":3", "\"stock\":10")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.price", is(49.90))).andExpect(jsonPath("$.stock", is(10)));

        mvc.perform(post("/api/products/" + id + "/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"tester\",\"rating\":5,\"comment\":\"bright\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.reviews.length()", is(1)));

        mvc.perform(delete("/api/products/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/products/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidInputWith400AndFieldMessages() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":-1,\"stock\":-5,\"categoryId\":\"books\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name", is("name is required")))
                .andExpect(jsonPath("$.fieldErrors.price", is("price must not be negative")))
                .andExpect(jsonPath("$.fieldErrors.stock", is("stock must not be negative")));
    }

    @Test
    void rejectsUnknownCategoryReference() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID.replace("electronics", "garden")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.categoryId", containsString("does not exist")));
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("{\"name\": "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns404ForUnknownProduct() throws Exception {
        mvc.perform(get("/api/products/does-not-exist")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
        mvc.perform(delete("/api/products/does-not-exist")).andExpect(status().isNotFound());
        mvc.perform(post("/api/products/does-not-exist/reviews").contentType(MediaType.APPLICATION_JSON)
                .content("{\"author\":\"x\",\"rating\":3}")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsReviewWithRatingOutOfRange() throws Exception {
        mvc.perform(post("/api/products/p-003/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"x\",\"rating\":9}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.rating", is("rating must be 1-5")));
    }

    @Test
    void aggregatesStatisticsPerCategory() throws Exception {
        String body = mvc.perform(get("/api/stats/categories")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode books = null;
        for (JsonNode n : json.readTree(body)) if (n.get("categoryId").asText().equals("books")) books = n;
        assertThat(books).isNotNull();
        assertThat(books.get("productCount").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(json.readTree(body).size()).isEqualTo(3);   // every category, also those without products
    }
}
