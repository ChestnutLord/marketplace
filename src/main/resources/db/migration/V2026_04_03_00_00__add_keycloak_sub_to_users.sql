-- Связь с субъектом Keycloak (JWT claim sub). Отдельная миграция: схема создаётся раньше, интеграция подключается явным шагом.
ALTER TABLE users
    ADD COLUMN keycloak_sub VARCHAR(255);

-- Строки из сида (и любые уже существующие без sub): детерминированные значения для FK в объявлениях.
UPDATE users
SET keycloak_sub = 'seed-user-' || id::text
WHERE keycloak_sub IS NULL;

ALTER TABLE users
    ALTER COLUMN keycloak_sub SET NOT NULL;

ALTER TABLE users
    ADD CONSTRAINT uq_users_keycloak_sub UNIQUE (keycloak_sub);
