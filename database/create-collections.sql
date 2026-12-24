USE flexpath_final;

CREATE TABLE collections (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    user_id INT NOT NULL,
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT fk_collections_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE collection_reviews (
    collection_id INT NOT NULL,
    review_id INT NOT NULL,
    PRIMARY KEY (collection_id, review_id),
    CONSTRAINT fk_cr_collection FOREIGN KEY (collection_id) REFERENCES collections(id) ON DELETE CASCADE,
    CONSTRAINT fk_cr_review FOREIGN KEY (review_id) REFERENCES reviews(id) ON DELETE CASCADE
);

INSERT INTO collections (name, description, user_id, is_public)
VALUES ('Texas Roadtrip Favorites', 'Must-stop spots across the Lone Star State', 1, TRUE);

INSERT INTO collection_reviews (collection_id, review_id)
SELECT 1, id FROM reviews WHERE restaurant_name = 'Bluebonnet Smokehouse & BBQ';