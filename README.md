# A06 – Document Databases and SQL vs NoSQL

**Team Project – IT · Vistula University · Technical presentation, advanced track (120 min)**

One Spring Boot REST API, one browser UI and **two interchangeable persistence adapters** – PostgreSQL (relational) and MongoDB (document) – used to compare relational and document data modelling, querying, indexing, transactions, integrity and testing with the *same* API contract and the *same* test suite.

## Authors and contributions

| Student | Student ID | GitHub | Contribution |
|---|---|---|---|
| Ozan Zaloglu | **79789** | [ozanzaloglu096](https://github.com/ozanzaloglu096) | Theory sections (relational and document modelling, querying, indexes, transactions, consistency, scaling), PostgreSQL schema and Flyway migrations, SQL adapter, shared contract test suite, measurement script, README |
| Murat Açıkgöz | **79865** | [murat79865](https://github.com/murat79865) | Architecture and API contract, MongoDB adapter and setup, browser frontend, curl/demo scenarios, deployment and troubleshooting sections |

Together: domain model, comparison, slides and review of each other's code. Narration voices: Ozan's sections are read by the voice *am_michael*, Murat's sections by *bm_george* (Kokoro TTS).

**Use of AI:** as permitted by the assignment, an AI assistant (Claude) was used to help write code, slides, speaker notes and to generate the narration. All demonstrations are real executions of the code in this repository; all screenshots in `doc/` were taken from the running application.

## Links

- GitHub repository (Ozan): https://github.com/ozanzaloglu096/presentation-a06-sql-vs-nosql
- GitHub repository (Murat): https://github.com/murat79865/presentation-a06-sql-vs-nosql
- YouTube recording (unlisted): https://www.youtube.com/watch?v=ycOWsR3sjw4
- PowerPoint (editable, full speaker notes): [presentation.pptx](presentation.pptx) – direct link: https://github.com/ozanzaloglu096/presentation-a06-sql-vs-nosql/blob/main/presentation.pptx
- PDF copy (optional): [presentation.pdf](presentation.pdf)
- Hosted demo: not available – local deployment only, see [Verification and deployment](#verification-and-deployment)

## Learning objectives

After the presentation a viewer should be able to:

1. Explain relational vs document data modelling (normalisation vs designing for access patterns).
2. Decide between embedding and referencing in a document database.
3. Write equivalent queries: SQL `JOIN` / `GROUP BY` vs MongoDB `find` / aggregation pipeline.
4. Explain indexes, transactions and consistency in both models and where integrity is enforced.
5. Hide the storage engine behind a port (interface) with interchangeable adapters.
6. Verify interchangeable adapters with one shared contract test suite.

## Contents and timestamps

- 00:00 Introduction: team, learning objectives, agenda, problem statement
- 07:40 Part 2 – Theory: relational model, schema, joins and N+1
- 13:16 Document model, embedding vs referencing, denormalisation, relationship patterns
- 23:37 Schema evolution, querying, aggregation, indexes
- 30:59 Transactions, design exercise (online order), consistency/CAP, scaling
- 38:19 When to choose which, common mistakes, decision guide
- 43:22 Part 3 – Architecture: layers, persistence port, domain records, request flow
- 52:34 REST API contract, validation, error handling, physical models, configuration
- 1:01:05 Part 4 – Code walkthrough: bootstrap, Maven, controller, service
- 1:08:27 SQL adapter (dynamic filters, N+1 avoidance, transactions)
- 1:11:46 MongoDB adapter (filters, $push, aggregation, mapping, indexes and seeding)
- 1:18:44 Live demo: two instances, UI, validation errors, CRUD and filters, curl
- 1:27:50 Live comparison: psql queries, MongoDB queries, execution plans, measurement
- 1:35:08 Extensions: PostgreSQL JSONB, MongoDB $jsonSchema validator, injection security
- 1:40:09 Part 5 – Testing strategy, shared contract suite, results, clean-checkout run
- 1:46:57 Deployment options, deployment status, troubleshooting
- 1:51:40 Part 6 – Comparison table, key takeaways, FAQ
- 1:58:42 Limitations, individual contributions, references, end (2:03:44)

## Repository structure

```
presentation-a06-sql-vs-nosql/
├── README.md
├── presentation.pptx          # editable slides, speaker notes = narration
├── presentation.pdf           # viewing copy
├── doc/
│   ├── architecture.png        # + .mmd sources for every diagram
│   ├── database-schema.png     # relational ER diagram
│   ├── document.png            # MongoDB document model
│   ├── sequence.png            # request flow POST /api/products
│   ├── decision.png            # SQL vs document decision guide
│   └── screenshots/            # UI (both engines), terminal outputs, tests
├── examples/
│   ├── catalogue-api/          # Spring Boot 3.3 / Java 21 application (backend + static frontend)
│   └── database/               # schema, seed data, queries.sql, mongo-queries.js
└── tests/
    ├── contract-test.sh        # shared HTTP contract verification (14 requests)
    └── measure.py              # small latency measurement of both adapters
```

## Application overview

**Domain:** product catalogue. Products belong to a category (1:N), have tags (N:M), flexible attributes and reviews (1:N).

![Architecture](doc/architecture.png)

- **Web layer** – `ProductController` (REST, DTOs, Bean Validation), `GlobalExceptionHandler` (uniform JSON errors).
- **Service** – `CatalogueService`: business rules (category must exist, tag normalisation, UUID ids, millisecond timestamps).
- **Port** – `CatalogueRepository` interface.
- **Adapters** – `SqlCatalogueRepository` (PostgreSQL, `NamedParameterJdbcTemplate`, Flyway) and `MongoCatalogueRepository` (MongoDB Java driver, `MongoSetup` for indexes and seed data). Selected with the Spring profile `sql` or `mongo` (`CATALOGUE_DB`).
- **Frontend** – `src/main/resources/static/index.html` (plain HTML/CSS/JS, fetch API): list, filters, detail, create/edit/delete, reviews, statistics, raw JSON, loading and error states.

| Design decision | Reason |
|---|---|
| Plain JDBC instead of JPA | every SQL statement (JOIN, GROUP BY, IN-batching) visible for the comparison |
| Driver `Document` API instead of Spring Data mapping | the stored document shape is explicit |
| Reviews and tags embedded in MongoDB | owned by the product, bounded, read together |
| Category referenced + name snapshot (extended reference) | category shared by many products |
| Integrity check in the service | MongoDB has no foreign keys; check works for both adapters |
| Ids generated in the application (UUID) | same id format for both engines |

**Limitations:** no public hosting yet; tiny data set (latency numbers are not a benchmark); MongoDB adapter performs one category lookup per listed product (N+1, found by measurement, documented); no `$jsonSchema` validator enabled; no authentication (out of scope, see topic A08).

## Prerequisites and setup

- JDK **21** (Maven not required – use the wrapper `./mvnw`, Maven 3.9)
- For running: PostgreSQL **16** and/or MongoDB **7.0** (local install or Docker)
- For tests: nothing else – embedded PostgreSQL (zonky) and embedded MongoDB (Flapdoodle) are downloaded on the first run (internet needed once)

Configuration via environment variables (see [`.env.example`](examples/catalogue-api/.env.example), no real credentials in Git):

| Variable | Default | Meaning |
|---|---|---|
| `CATALOGUE_DB` | `sql` | `sql` = PostgreSQL adapter, `mongo` = MongoDB adapter |
| `PORT` | `8080` | HTTP port |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/catalogue` / `postgres` / `postgres` | PostgreSQL connection |
| `MONGO_URI` | `mongodb://localhost:27017/catalogue` | MongoDB connection |

Optional databases with Docker:

```bash
docker run -d --name pg -p 5432:5432 -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=catalogue postgres:16
docker run -d --name mongo -p 27017:27017 mongo:7.0
```

### Build, test and run

```bash
cd examples/catalogue-api
./mvnw test                     # 28 tests against real PostgreSQL + real MongoDB
./mvnw package -DskipTests      # -> target/catalogue-api-1.0.0.jar

# PostgreSQL adapter (Flyway creates schema + demo data in the empty database "catalogue")
CATALOGUE_DB=sql PORT=8080 DB_PASSWORD=postgres java -jar target/catalogue-api-1.0.0.jar

# MongoDB adapter (indexes + demo data created at startup)
CATALOGUE_DB=mongo PORT=8081 MONGO_URI=mongodb://localhost:27017/catalogue java -jar target/catalogue-api-1.0.0.jar
```

Expected log lines: `Successfully applied 2 migrations` (sql) or `Seeding MongoDB demo data` (mongo), then `Tomcat started on port 8080`.
Open http://localhost:8080 (PostgreSQL) and http://localhost:8081 (MongoDB). The header badge shows the active engine. `GET /actuator/health` returns `{"status":"UP"}`.

## API and database

### Contract (identical for both adapters)

| Method | Path | Success | Errors |
|---|---|---|---|
| GET | `/api/products?categoryId=&minPrice=&maxPrice=&tag=&q=` | 200 | 400 (bad parameter type) |
| GET | `/api/products/{id}` | 200 | 404 |
| POST | `/api/products` | 201 + `Location` | 400 |
| PUT | `/api/products/{id}` | 200 | 400, 404 |
| DELETE | `/api/products/{id}` | 204 | 404 |
| POST | `/api/products/{id}/reviews` | 201 | 400, 404 |
| GET | `/api/categories`, `/api/stats/categories`, `/api/info` | 200 | – |

Validation: `name` required (≤120), `price` ≥ 0 with ≤ 2 decimals, `stock` ≥ 0, `categoryId` must exist, ≤ 10 non-blank tags, review `rating` 1–5. Error body:

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/products", "fieldErrors": { "name": "name is required", "price": "price must not be negative" } }
```

### Example requests

```bash
curl -s localhost:8080/api/products?tag=office
curl -s localhost:8080/api/products/p-001
curl -s -i -X POST localhost:8081/api/products -H "Content-Type: application/json" \
  -d '{"name":"Desk Lamp","price":59.90,"stock":3,"categoryId":"electronics","tags":["office","LED"],"attributes":{"watts":7}}'
# -> HTTP/1.1 201, Location: http://localhost:8081/api/products/<uuid>
curl -s -X PUT localhost:8080/api/products/<id> -H "Content-Type: application/json" \
  -d '{"name":"Desk Lamp","price":49.90,"stock":10,"categoryId":"electronics"}'
curl -s -X POST localhost:8080/api/products/p-003/reviews -H "Content-Type: application/json" -d '{"author":"me","rating":5}'
curl -s -i -X DELETE localhost:8080/api/products/<id>          # 204, second time 404
curl -s -i -X POST localhost:8080/api/products -H "Content-Type: application/json" -d '{"name":"","price":-1}'   # 400
curl -s -i localhost:8081/api/products/does-not-exist          # 404
curl -s localhost:8080/api/stats/categories
```

### Relational model (PostgreSQL)

![Schema](doc/database-schema.png)

`categories` 1:N `products` (FK `ON DELETE RESTRICT`), `products` 1:N `reviews` and `product_tags` (`ON DELETE CASCADE`), `CHECK` constraints on price, stock and rating, `JSONB` attributes, indexes on `category_id`, `price`, `reviews.product_id`, `product_tags.tag`. Migrations: [V1](examples/database/V1__create_catalogue_schema.sql), [V2 demo data](examples/database/V2__seed_demo_data.sql). Practical queries (JOIN, LEFT JOIN + GROUP BY, N:M, JSONB operators, transaction with ROLLBACK, EXPLAIN): [queries.sql](examples/database/queries.sql).

### Document model (MongoDB)

![Document model](doc/document.png)

Collections `products` (category snapshot, `tags` array, `attributes` sub-document, embedded `reviews`) and `categories`. Indexes: `category._id`, `price`, multikey `tags`, unique `categories.name`. Equivalent queries (find, aggregation, `$push`/`$inc` atomic update, explain, denormalised rename): [mongo-queries.js](examples/database/mongo-queries.js).

## Verification and deployment

### Automated tests

```bash
cd examples/catalogue-api && ./mvnw test
```

| Test class | Tests | Database |
|---|---|---|
| `CatalogueServiceTest` | 4 | none (in-memory fake repository) |
| `SqlAdapterContractTest` | 10 shared + 2 SQL-specific (FK/CHECK/RESTRICT enforced by DB, JOIN) | embedded PostgreSQL |
| `MongoAdapterContractTest` | 10 shared + 2 Mongo-specific (raw document shape, DB accepts dangling reference) | embedded MongoDB 7.0 |

Actual result: **28 tests, 0 failures** ([screenshot](doc/screenshots/terminal-mvn-test.png)).

### HTTP contract script (any running instance)

```bash
tests/contract-test.sh http://localhost:8080   # Result: 14 passed, 0 failed (postgresql)
tests/contract-test.sh http://localhost:8081   # Result: 14 passed, 0 failed (mongodb)
```

### Manual scenario

1. Open the UI, check the engine badge. 2. Click a product → detail, reviews, raw JSON. 3. Save with empty name and negative price → field errors (400). 4. Create a product in *Stationery* → success message, list and statistics update. 5. Filter by tag `office`. 6. Add a review (rating 9 → error, rating 5 → OK). 7. Delete → product disappears. 8. Restart the application → data persists.

### Measurement

`python3 tests/measure.py http://localhost:8080 http://localhost:8081` – median latency of identical requests ([output](doc/screenshots/terminal-measure.png)). Measured on a 2-CPU Linux VM, client, servers and databases on one host, 5–7 products: **not a benchmark**; the main finding is an N+1 category lookup in our MongoDB adapter.

### Deployment

The application is a single executable jar configured entirely by environment variables (`PORT`, `CATALOGUE_DB`, `DB_*`, `MONGO_URI`) with a health endpoint `/actuator/health`. It can be deployed to any free-tier JVM/container host with a hosted PostgreSQL (e.g. Neon, Supabase) and MongoDB Atlas M0. **For this submission only a local deployment was demonstrated** (reproducible with the commands above); public hosting was not completed before the recording.

### Screenshots

| PostgreSQL | MongoDB |
|---|---|
| ![](doc/screenshots/ui-list-postgresql.png) | ![](doc/screenshots/ui-list-mongodb.png) |
| ![](doc/screenshots/ui-validation-postgresql.png) | ![](doc/screenshots/ui-detail-mongodb.png) |

More in [doc/screenshots](doc/screenshots).

### Troubleshooting

| Problem | Fix |
|---|---|
| `Connection refused` on 5432 / 27017 | start the database or fix `DB_URL` / `MONGO_URI` |
| `password authentication failed` | set `DB_USER` / `DB_PASSWORD` |
| Flyway `Found non-empty schema` | use a fresh empty database `catalogue` |
| Mongo instance shows an empty list | wrong database name in `MONGO_URI` (MongoDB creates databases lazily) |
| `No qualifying bean of type CatalogueRepository` | `CATALOGUE_DB` must be exactly `sql` or `mongo` |
| Tests fail downloading embedded databases | run once with internet access (binaries are cached afterwards) |

## References

- PostgreSQL 16 Documentation – https://www.postgresql.org/docs/16/
- PostgreSQL JSON types – https://www.postgresql.org/docs/16/datatype-json.html
- MongoDB Manual: Data Modeling – https://www.mongodb.com/docs/manual/data-modeling/
- MongoDB Manual: Aggregation – https://www.mongodb.com/docs/manual/aggregation/
- MongoDB Manual: Transactions – https://www.mongodb.com/docs/manual/core/transactions/
- MongoDB Manual: Schema Validation – https://www.mongodb.com/docs/manual/core/schema-validation/
- MongoDB Java Driver – https://www.mongodb.com/docs/drivers/java/sync/current/
- Spring Boot Reference Documentation – https://docs.spring.io/spring-boot/
- Flyway Documentation – https://documentation.red-gate.com/flyway
- Embedded PostgreSQL (zonky) – https://github.com/zonkyio/embedded-postgres
- Flapdoodle Embedded MongoDB – https://github.com/flapdoodle-oss/de.flapdoodle.embed.mongo
- Kokoro TTS (narration voices, Apache-2.0) – https://huggingface.co/hexgrad/Kokoro-82M
- M. Kleppmann, *Designing Data-Intensive Applications*, O'Reilly, 2017
- E. F. Codd, "A Relational Model of Data for Large Shared Data Banks", *Communications of the ACM* 13(6), 1970

Demo data only; no real personal data. Licences of all dependencies respected (Apache-2.0 / PostgreSQL / SSPL server not redistributed).
