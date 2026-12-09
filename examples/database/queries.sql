-- Practical SQL used in the presentation (run with: psql -h localhost -U postgres -d catalogue -f queries.sql)

-- 1. JOIN: products with their category name
SELECT p.name, c.name AS category, p.price
FROM products p JOIN categories c ON c.id = p.category_id
ORDER BY p.price DESC;

-- 2. 1:N aggregation: average rating per product (LEFT JOIN keeps products without reviews)
SELECT p.name, COUNT(r.id) AS reviews, ROUND(AVG(r.rating), 2) AS avg_rating
FROM products p LEFT JOIN reviews r ON r.product_id = p.id
GROUP BY p.id, p.name
ORDER BY reviews DESC, p.name;

-- 3. GROUP BY: statistics per category (same as GET /api/stats/categories)
SELECT c.name, COUNT(p.id) AS products, ROUND(AVG(p.price), 2) AS avg_price, COALESCE(SUM(p.stock), 0) AS stock
FROM categories c LEFT JOIN products p ON p.category_id = c.id
GROUP BY c.id, c.name ORDER BY c.name;

-- 4. N:M through the join table: products tagged 'office'
SELECT p.name FROM products p
JOIN product_tags t ON t.product_id = p.id
WHERE t.tag = 'office' ORDER BY p.name;

-- 5. JSONB: query the flexible attributes column (document-style data inside PostgreSQL)
SELECT name, attributes->>'author' AS author, (attributes->>'pages')::int AS pages
FROM products WHERE attributes ? 'pages' ORDER BY pages DESC;

-- 6. Transaction: both statements succeed or neither does
BEGIN;
UPDATE products SET stock = stock - 1 WHERE id = 'p-003';
INSERT INTO reviews (product_id, author, rating, comment, created_at) VALUES ('p-003', 'demo-buyer', 5, 'Bought in a transaction', now());
ROLLBACK;  -- demo: nothing is persisted

-- 7. Execution plan
EXPLAIN SELECT * FROM products WHERE category_id = 'books';
