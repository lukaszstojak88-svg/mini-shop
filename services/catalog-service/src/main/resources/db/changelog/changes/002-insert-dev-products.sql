--liquibase formatted sql

--changeset mini-shop:002-insert-dev-products context:dev
-- DEV-ONLY sample data: runs only with SPRING_LIQUIBASE_CONTEXTS=dev (docker-compose).
INSERT INTO product (name, description, price, stock) VALUES
    ('Bluetooth headphones', 'Over-ear wireless headphones with active noise cancelling.', 249.00, 12),
    ('Mechanical keyboard', 'Full-size keyboard with tactile switches and backlight.', 389.00, 25),
    ('Wireless mouse', 'Ergonomic mouse with a silent click and USB receiver.', 129.00, 40),
    ('27-inch monitor', 'QHD IPS monitor with a height-adjustable stand.', 1199.00, 4),
    ('USB-C hub', '7-in-1 hub with HDMI, card reader and power delivery.', 159.00, 0),
    ('Laptop stand', 'Foldable aluminium stand for laptops up to 16 inches.', 99.00, 18),
    ('Full HD webcam', '1080p webcam with a privacy shutter and dual microphones.', 219.00, 9),
    ('Portable SSD 1 TB', 'Pocket-sized USB-C SSD with read speeds up to 1000 MB/s.', 449.00, 7);

--rollback DELETE FROM product WHERE name IN ('Bluetooth headphones', 'Mechanical keyboard', 'Wireless mouse', '27-inch monitor', 'USB-C hub', 'Laptop stand', 'Full HD webcam', 'Portable SSD 1 TB');
