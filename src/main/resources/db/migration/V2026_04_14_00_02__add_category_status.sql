ALTER TABLE categories
    ADD COLUMN status VARCHAR(40) NOT NULL DEFAULT 'ACTIVE';

CREATE INDEX idx_categories_status ON categories (status);
