-- Product mapping is present in the shared workspace. Customer, Order, and
-- OrderItem mappings are currently placeholders, so related seed rows are
-- intentionally not guessed here (incorrect columns would fail startup).
INSERT INTO products (name, sku, description, price, stock_quantity, active) VALUES
    ('Laptop', 'LAP-001', 'Business laptop', 899.99, 25, TRUE),
    ('Wireless Mouse', 'MOUSE-001', 'Ergonomic wireless mouse', 29.99, 100, TRUE),
    ('Mechanical Keyboard', 'KEY-001', 'Compact mechanical keyboard', 79.50, 42, TRUE),
    ('Legacy Webcam', 'CAM-OLD', 'Discontinued 1080p webcam', 39.00, 8, FALSE);