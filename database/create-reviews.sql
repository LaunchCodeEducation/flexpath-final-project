-- 1. Create the reviews table
CREATE TABLE reviews (
    id INT NOT NULL AUTO_INCREMENT,
    restaurant_name VARCHAR(150) NOT NULL,
    PRIMARY KEY (id)
);

-- 2. Insert sample data (USA restaurants)
INSERT INTO reviews (restaurant_name)
VALUES
    ('The Rusty Anchor Seafood Shack'),
    ('Bluebonnet Smokehouse & BBQ'),
    ('Golden Gate Sourdough Bistro'),
    ('Windy City Deep Dish Co.'),
    ('Peachtree Southern Kitchen');

-- 3. Verify your table and data
SELECT * FROM reviews;
