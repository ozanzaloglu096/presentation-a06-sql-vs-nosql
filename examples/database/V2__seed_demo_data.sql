-- Demo data only (no real personal data).
INSERT INTO categories (id, name, description) VALUES
 ('books',       'Books',       'Printed and electronic books'),
 ('electronics', 'Electronics', 'Gadgets and accessories'),
 ('stationery',  'Stationery',  'Notebooks, pens and office supplies');

INSERT INTO products (id, name, description, price, stock, category_id, attributes, created_at, updated_at) VALUES
 ('p-001', 'Designing Data-Intensive Applications', 'Classic book about data systems', 189.00, 12, 'books',
  '{"author": "Martin Kleppmann", "pages": 616, "format": "paperback"}', now(), now()),
 ('p-002', 'MongoDB: The Definitive Guide', 'Introduction to document databases', 149.90, 7, 'books',
  '{"author": "Shannon Bradshaw", "pages": 514, "format": "paperback"}', now(), now()),
 ('p-003', 'Wireless Mouse M2', 'Quiet ergonomic mouse', 79.99, 40, 'electronics',
  '{"colour": "black", "connectivity": "bluetooth", "batteryMonths": 18}', now(), now()),
 ('p-004', 'USB-C Hub 7-in-1', 'HDMI, 3x USB-A, SD, PD charging', 129.00, 0, 'electronics',
  '{"ports": 7, "hdmi": "4K@30Hz"}', now(), now()),
 ('p-005', 'Dotted Notebook A5', '120 pages, 100 gsm paper', 24.50, 120, 'stationery',
  '{"pages": 120, "paperGsm": 100, "colour": "navy"}', now(), now());

INSERT INTO product_tags (product_id, tag) VALUES
 ('p-001', 'databases'), ('p-001', 'bestseller'),
 ('p-002', 'databases'), ('p-002', 'nosql'),
 ('p-003', 'office'),    ('p-003', 'wireless'),
 ('p-004', 'office'),    ('p-004', 'usb-c'),
 ('p-005', 'office'),    ('p-005', 'paper');

INSERT INTO reviews (product_id, author, rating, comment, created_at) VALUES
 ('p-001', 'demo-user-1', 5, 'Best book on the topic', now()),
 ('p-001', 'demo-user-2', 4, 'Dense but worth it', now()),
 ('p-003', 'demo-user-3', 4, 'Comfortable', now());
