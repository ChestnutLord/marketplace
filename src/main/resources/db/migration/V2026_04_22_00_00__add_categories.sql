-- Added base categories and subcategories for production.

INSERT INTO categories (name, parent_id, status) VALUES
    ('Электротехника', NULL, 'ACTIVE'),
    ('Одежда', NULL, 'ACTIVE'),
    ('Мебель', NULL, 'ACTIVE');

INSERT INTO categories (name, parent_id, status) VALUES
    ('Смартфоны', 1, 'ACTIVE'),
    ('Ноутбуки', 1, 'ACTIVE'),
    ('Телевизоры', 1, 'ACTIVE'),
    ('Мужская одежда', 2, 'ACTIVE'),
    ('Женская одежда', 2, 'ACTIVE'),
    ('Обувь', 2, 'ACTIVE'),
    ('Диваны', 3, 'ACTIVE'),
    ('Столы', 3, 'ACTIVE'),
    ('Стулья', 3, 'ACTIVE');
