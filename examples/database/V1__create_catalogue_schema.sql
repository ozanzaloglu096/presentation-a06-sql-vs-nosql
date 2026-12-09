-- Relational model for the product catalogue (PostgreSQL).
-- categories 1:N products, products 1:N reviews, products N:M tags (via product_tags).

CREATE TABLE categories (
    id          VARCHAR(40)  PRIMARY KEY,
    name        VARCHAR(80)  NOT NULL UNIQUE,
    description TEXT
);

CREATE TABLE products (
    id          VARCHAR(36)    PRIMARY KEY,
    name        VARCHAR(120)   NOT NULL,
    description TEXT,
    price       NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    stock       INTEGER        NOT NULL CHECK (stock >= 0),
    category_id VARCHAR(40)    NOT NULL REFERENCES categories (id) ON DELETE RESTRICT,
    attributes  JSONB          NOT NULL DEFAULT '{}'::jsonb,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL
);

CREATE TABLE product_tags (
    product_id VARCHAR(36) NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    tag        VARCHAR(40) NOT NULL,
    PRIMARY KEY (product_id, tag)
);

CREATE TABLE reviews (
    id         BIGSERIAL    PRIMARY KEY,
    product_id VARCHAR(36)  NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    author     VARCHAR(60)  NOT NULL,
    rating     SMALLINT     NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    TEXT,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_products_category ON products (category_id);
CREATE INDEX idx_products_price    ON products (price);
CREATE INDEX idx_reviews_product   ON reviews (product_id);
CREATE INDEX idx_product_tags_tag  ON product_tags (tag);
