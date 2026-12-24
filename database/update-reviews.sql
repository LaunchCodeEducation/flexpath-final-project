USE flexpath_final;

-- Add the new columns to your reviews table
ALTER TABLE reviews
    ADD COLUMN cuisine VARCHAR(60) NULL,
    ADD COLUMN review_text TEXT NULL,
    ADD COLUMN owner_username VARCHAR(255) NULL,
    ADD COLUMN is_public BOOLEAN NOT NULL DEFAULT TRUE;

-- Give your 5 existing restaurants an owner from your users table
SET SQL_SAFE_UPDATES = 0;
UPDATE reviews
SET owner_username = (SELECT username FROM users LIMIT 1)
WHERE owner_username IS NULL;
SET SQL_SAFE_UPDATES = 1;

-- Connect reviews to the users table
ALTER TABLE reviews
    MODIFY COLUMN owner_username VARCHAR(255) NOT NULL,
    ADD CONSTRAINT fk_reviews_owner FOREIGN KEY (owner_username) REFERENCES users(username) ON DELETE CASCADE;

-- Create the collections table
CREATE TABLE collections (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    owner_username VARCHAR(255) NOT NULL,
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT fk_collections_owner FOREIGN KEY (owner_username) REFERENCES users(username) ON DELETE CASCADE
);

-- Create the table that links collections and reviews
CREATE TABLE collection_reviews (
    collection_id INT NOT NULL,
    review_id INT NOT NULL,
    PRIMARY KEY (collection_id, review_id),
    CONSTRAINT fk_cr_collection FOREIGN KEY (collection_id) REFERENCES collections(id) ON DELETE CASCADE,
    CONSTRAINT fk_cr_review FOREIGN KEY (review_id) REFERENCES reviews(id) ON DELETE CASCADE
);