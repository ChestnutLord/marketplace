CREATE TABLE user_view_statistics
(
    user_id        BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    category_stats JSONB     NOT NULL DEFAULT '{}'::jsonb,
    price_stats    JSONB     NOT NULL DEFAULT '{}'::jsonb,
    updated_at     TIMESTAMP NOT NULL DEFAULT now()
);
