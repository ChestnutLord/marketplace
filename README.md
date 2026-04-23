# Marketplace

возможно внесу мелкие улучшение если обнаружу такие.

Pet-проект API маркетплейса на Spring Boot с event-driven сценариями: объявления, рекомендации, лидерборд и email-уведомления.

## Description

Проект демонстрирует backend-архитектуру с комбинацией синхронных REST API и асинхронной обработки через Kafka.
Ключевые сценарии:

- управление пользователями, категориями, объявлениями и комментариями;
- персональные рекомендации на основе просмотров объявлений;
- лидерборд пользователей по набранным баллам;
- notification service для email-уведомлений по событиям.

## Stack

Основные технологии:

- Java 21
- Spring Boot 4.0.3
- Spring Data JPA
- Spring Security OAuth2 Resource Server (Keycloak)
- Spring Kafka
- Spring Data Redis
- Spring Mail
- Flyway
- MapStruct
- Lombok
- OpenAPI/Swagger (`springdoc` 3.0.2)

Инфраструктура:

- PostgreSQL 16
- Redis 7
- Apache Kafka 4.1.1 (3 брокера)
- Keycloak 26.2
- MinIO
- Docker / Docker Compose

## Pre-deployment requirements

- Java 21+
- Docker
- Docker Compose

## Fast start

1. Клонировать репозиторий:

```bash
git clone https://gitlab.com/ChestnutLord/marketplace.git
cd marketplace
```

2. Создать `.env` из шаблона:

```bash
cp .env.exapmle .env
```

3. Собрать приложение:

```bash
./gradlew clean bootJar
```

4. Запустить инфраструктуру и приложение:

```bash
docker compose up -d --build
```

5. Проверить Swagger UI:

- [http://localhost:8080/api/swagger-ui.html](http://localhost:8080/api/swagger-ui.html)

## Main endpoints

- API: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/api/swagger-ui.html`
- Keycloak: `http://localhost:8180`
- MinIO API: `http://localhost:9000`
- MinIO Console: `http://localhost:9090`
- RedisInsight: `http://localhost:5540`

## Flow: Recommendations

Как формируются рекомендации:

1. Пользователь открывает объявление (`GET /api/ads/{id}`).
2. `AdViewTrackingService`:
   - обновляет online-профиль в Redis (`категории` + `диапазон цены`, TTL 4 часа);
   - отправляет событие просмотра в Kafka (`ad-view-events`).
3. `AdViewKafkaListener` батчит события в памяти и раз в 8 секунд сохраняет агрегаты в PostgreSQL (`user_view_statistics`) через `UserViewStatisticsService`.
4. При запросе `GET /api/recommendations`:
   - `RecommendationService` берет top-3 категории и top-1 price range из Redis;
   - при пустом профиле восстанавливает его из PostgreSQL обратно в Redis;
   - выбирает активные объявления по top-категориям и фильтрует по top price range.

## Flow: Leaderboard

Как работает лидерборд:

1. Бизнес-действия (например, создание объявления) создают событие начисления баллов (`USER_POINTS_AWARDED`).
2. Событие попадает в Kafka topic `user-points-events`.
3. `LeaderboardKafkaListener` читает событие и вызывает `LeaderboardService.applyPoints(...)`.
4. `LeaderboardService` хранит рейтинг в Redis ZSET (`leaderboard:users`).
5. API:
   - `GET /api/leaderboard/users` — топ пользователей;
   - `GET /api/leaderboard/users/{userId}` — баллы конкретного пользователя.
6. Ежедневный reset выполняется по cron (`LeaderboardDailyResetScheduler`).

## Flow: Notification service

Как работает сервис уведомлений:

1. Доменные события публикуются в Kafka:
   - `USER_CREATED`
   - `COMMENT_REPLY_CREATED`
   - `AD_PRICE_CHANGED`
   - `AD_CATEGORY_CHANGED`
2. `NotificationKafkaListener` подписан на соответствующие топики и десериализует payload.
3. `NotificationEmailService` определяет получателя и отправляет email через `JavaMailSender`.
4. Результат отправки логируется (успех/ошибка), некорректные payload или отсутствие email не валят приложение.

