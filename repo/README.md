# Pet Platform API

Backend service for the **Pet Supplies Trading and Cooking Practice Management Platform**.

## Scope (Current)

Scaffold + **Modules 2-13** are implemented.

Implemented now:
- Username/password login
- Password format validation (minimum 8 chars, must include letters and numbers)
- Account lockout for 15 minutes after 5 consecutive failed attempts
- JWT access token issuance and validation
- Refresh token issuance and access token refresh
- Logout with access token invalidation (blacklist)
- Protected identity endpoint
- Admin-only user CRUD
- Admin user search and role enumeration
- Authenticated self-profile endpoint
- Category/Brand/Attribute management
- Product (SPU/SKU) CRUD and status transitions
- Inventory query, adjustment, logs, threshold configuration
- Messaging session/message APIs and recall/read status
- Notification query and read state APIs
- Cooking process, execution checkpoint, and technique-card APIs
- Achievement report, review, and attachment version APIs
- Reporting indicator/metrics/saved-report APIs
- Security dual-approval, audit-log query, and scheduler job trigger APIs

## Prerequisites

- Docker + Docker Compose
- (Optional) Java 17 + Maven 3.9 for local test execution

## Quick Start

1. Copy environment template:
   ```bash
   cp .env.example .env
   ```
2. Start services:
   ```bash
   docker compose up --build -d
   ```
3. Check app health:
   ```bash
   curl http://localhost:${APP_PORT:-8080}/actuator/health
   ```

## Run Tests

```bash
./run_tests.sh
```

## Auth API (Implemented)

- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `POST /api/auth/logout` (requires bearer token)
- `GET /api/auth/me` (requires bearer token)

## User API (Implemented)

- `GET /api/users/me` (authenticated)
- `GET /api/users` (admin)
- `GET /api/users/roles` (admin)
- `POST /api/users` (admin)
- `PUT /api/users/{userId}` (admin)
- `DELETE /api/users/{userId}` (admin)

## Additional Implemented API Groups

- `Category`: `/api/categories`
- `Brand`: `/api/brands`
- `Attribute`: `/api/attributes`
- `Product/SPU/SKU`: `/api/products/**`
- `Inventory`: `/api/products/skus/{skuId}/inventory/**`
- `Messaging`: `/api/im/**`
- `Notification`: `/api/notifications/**`
- `Cooking`: `/api/cooking/**`
- `Achievement`: `/api/achievements/**`
- `Reporting`: `/api/reports/**`
- `Admin/Security/Scheduler`: `/api/admin/**`

No default runtime user is seeded in MySQL. Create users through future User module or direct SQL for manual local testing.

## Service Endpoints

- App: `http://localhost:${APP_PORT:-8080}`
- Health: `http://localhost:${APP_PORT:-8080}/actuator/health`
- MySQL: `localhost:${MYSQL_PORT:-3306}`

## Directory Highlights

- `src/main/java/com/petplatform/` — application source
- `src/main/resources/db/migration/` — Flyway migrations
- `src/test/java/com/petplatform/unit/` — unit tests
- `src/test/java/com/petplatform/api/` — API/integration tests
- `unit_tests/` — requested top-level unit test placeholder directory
- `API_tests/` — requested top-level API test placeholder directory
- `../docs/design.md` and `../docs/api-spec.md` — project docs
