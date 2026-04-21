# docs/design.md
## Technical Architecture Design
### Pet Supplies Trading and Cooking Practice Management Platform — Backend API Service

---

## 7.1 System Overview

This system is a monolithic Spring Boot 3.2.x backend API service that serves four user roles — platform administrators, merchant operators, regular buyers, and reviewers — across two distinct but integrated business domains: a pet supplies trading platform and a cooking practice management system. The application exposes a REST API for all resource operations and a STOMP-over-WebSocket interface for real-time instant messaging. It connects exclusively to a local MySQL 8.0 database, stores all files on the local filesystem, and operates entirely offline with no external service dependencies. The system enforces JWT-based authentication, role-based access control, field-level AES-256 encryption for PII, append-only audit logging, and a dual-approval workflow for critical operations.

**Current implementation status:** Scaffold + **Modules 2-13** are implemented in this repository baseline (Auth, User/Role, Category/Brand/Attribute, Product/SPU-SKU, Inventory, Messaging, Notification, Cooking, Achievement/Attachment, Reporting, Security/Compliance, Scheduled Jobs). Verification is currently available through unit/API test suites in `unit_tests/` and `API_tests/`.

---

## 7.2 Architecture Choice and Reasoning

**Pattern:** Layered Modular Monolith

The system is structured as a single deployable Spring Boot application organized into domain packages (`auth`, `user`, `product`, `inventory`, `messaging`, `notification`, `cooking`, `achievement`, `reporting`, `security`, `scheduler`, `common`). Each domain package follows a three-layer structure: Controller → Service → Repository.

**Justification:**
- The prompt explicitly specifies "monolithic Spring Boot application (no microservices)"
- The fully offline constraint eliminates any motivation for distributed deployment
- All domains share the same MySQL instance and user session context, making a monolith the natural fit
- A modular internal structure preserves clear domain boundaries without the operational overhead of microservices

---

## 7.3 Module Breakdown

| Module | Responsibilities | Boundaries | Depends On |
|--------|-----------------|------------|------------|
| `common` | API response wrapper, global exception handler, base entity, pagination, utility | No business logic | None |
| `auth` | Login, JWT issuance/validation, lockout tracking, Spring Security config | No user management | `user` (read-only) |
| `user` | User CRUD, role assignment, profile | No auth logic | `common` |
| `product` | SPU/SKU CRUD, listing/delisting, batch import/export | No inventory logic | `category`, `brand`, `attribute` |
| `category` | Category tree CRUD, depth enforcement | No product logic | `common` |
| `brand` | Brand CRUD | No product logic | `common` |
| `attribute` | Attribute definition CRUD | No product logic | `common` |
| `inventory` | Stock tracking, alert threshold, inventory log | No order processing | `product`, `notification` |
| `messaging` | WebSocket session, message CRUD, dedup, recall, retention | No notification dispatch | `notification`, `auth` |
| `notification` | Notification creation, query, mark-read | No message logic | `user` |
| `cooking` | Process/Step/Timer/Reminder CRUD, execution, checkpoint | No notification dispatch | `notification` |
| `achievement` | Report CRUD, attachment versioning, template export | No review decision | `user`, `notification` |
| `reporting` | Indicator definitions, metrics aggregation, report query/export | No raw data mutation | all domain modules (read) |
| `security` | Dual approval workflow, field encryption service, audit log service | No business logic | `user`, `notification` |
| `scheduler` | Cron job wiring, manual trigger endpoints, backup invocation | No direct data mutation | `reporting`, `messaging`, `cooking` |

---

## 7.4 Domain and Data Model

### Authentication & Users

```
users
  id BIGINT PK AUTO_INCREMENT
  username VARCHAR(64) UNIQUE NOT NULL
  password_hash VARCHAR(255) NOT NULL         -- BCrypt
  role ENUM('ADMIN','MERCHANT','BUYER','REVIEWER') NOT NULL
  phone_encrypted VARCHAR(512)                -- AES-256 encrypted
  id_number_encrypted VARCHAR(512)            -- AES-256 encrypted
  failed_attempts TINYINT DEFAULT 0
  lockout_until DATETIME NULL
  created_at DATETIME NOT NULL
  updated_at DATETIME NOT NULL
  deleted_at DATETIME NULL

refresh_tokens
  id BIGINT PK
  user_id BIGINT FK(users.id)
  token_hash VARCHAR(255) UNIQUE NOT NULL
  expires_at DATETIME NOT NULL
  revoked BOOLEAN DEFAULT FALSE
  created_at DATETIME NOT NULL

access_token_blacklist
  id BIGINT PK
  jti VARCHAR(64) UNIQUE NOT NULL
  expires_at DATETIME NOT NULL
  revoked_at DATETIME NOT NULL
```

### Category / Brand / Attribute

```
categories
  id BIGINT PK
  parent_id BIGINT FK(categories.id) NULL    -- NULL = root
  name VARCHAR(128) NOT NULL
  depth TINYINT NOT NULL                     -- 1–4
  sort_order INT DEFAULT 0
  created_at DATETIME NOT NULL
  updated_at DATETIME NOT NULL

brands
  id BIGINT PK
  name VARCHAR(128) UNIQUE NOT NULL
  description TEXT NULL
  created_at DATETIME NOT NULL

attributes
  id BIGINT PK
  name VARCHAR(64) NOT NULL
  type ENUM('TEXT','ENUM','NUMBER') NOT NULL
  created_at DATETIME NOT NULL

attribute_values
  id BIGINT PK
  attribute_id BIGINT FK(attributes.id)
  value VARCHAR(128) NOT NULL
```

### Product (SPU / SKU)

```
spus
  id BIGINT PK
  product_code VARCHAR(64) UNIQUE NOT NULL
  name VARCHAR(255) NOT NULL
  description TEXT NULL
  category_id BIGINT FK(categories.id)
  brand_id BIGINT FK(brands.id)
  merchant_id BIGINT FK(users.id)
  status ENUM('DRAFT','LISTED','DELISTED') NOT NULL DEFAULT 'DRAFT'
  created_at DATETIME NOT NULL
  updated_at DATETIME NOT NULL
  deleted_at DATETIME NULL

skus
  id BIGINT PK
  spu_id BIGINT FK(spus.id)
  barcode VARCHAR(64) UNIQUE NOT NULL
  price DECIMAL(12,2) NOT NULL
  stock INT NOT NULL DEFAULT 0
  alert_threshold INT NOT NULL DEFAULT 10
  created_at DATETIME NOT NULL
  updated_at DATETIME NOT NULL

sku_attribute_values
  id BIGINT PK
  sku_id BIGINT FK(skus.id)
  attribute_id BIGINT FK(attributes.id)
  attribute_value_id BIGINT FK(attribute_values.id)

inventory_logs
  id BIGINT PK
  sku_id BIGINT FK(skus.id)
  delta INT NOT NULL                         -- positive=in, negative=out
  stock_after INT NOT NULL
  reason VARCHAR(255) NULL
  operator_id BIGINT FK(users.id)
  created_at DATETIME NOT NULL
```

### Instant Messaging

```
im_sessions
  id BIGINT PK
  type ENUM('ONE_ON_ONE','GROUP') NOT NULL
  creator_id BIGINT FK(users.id)
  created_at DATETIME NOT NULL

im_session_participants
  session_id BIGINT FK(im_sessions.id)
  user_id BIGINT FK(users.id)
  joined_at DATETIME NOT NULL
  PRIMARY KEY (session_id, user_id)

messages
  id BIGINT PK
  session_id BIGINT FK(im_sessions.id)
  sender_id BIGINT FK(users.id)
  type ENUM('TEXT','IMAGE') NOT NULL
  content TEXT NULL                          -- text content or NULL for image
  image_path VARCHAR(512) NULL               -- local path for image type
  image_fingerprint VARCHAR(64) NULL         -- SHA-256 hex for dedup
  recalled BOOLEAN DEFAULT FALSE
  sent_at DATETIME NOT NULL
  deleted_at DATETIME NULL                   -- soft delete at 180 days

message_statuses
  id BIGINT PK
  message_id BIGINT FK(messages.id)
  recipient_id BIGINT FK(users.id)
  delivered_at DATETIME NULL
  read_at DATETIME NULL
```

### Notifications

```
notifications
  id BIGINT PK
  recipient_id BIGINT FK(users.id)
  event_type ENUM('ORDER_STATUS','REVIEW_RESULT','REPORT_READY','INVENTORY_ALERT','SYSTEM') NOT NULL
  title VARCHAR(255) NOT NULL
  body TEXT NOT NULL
  reference_id BIGINT NULL                   -- polymorphic reference to source entity
  reference_type VARCHAR(64) NULL
  delivered_at DATETIME NOT NULL
  read_at DATETIME NULL
```

### Cooking Process

```
processes
  id BIGINT PK
  creator_id BIGINT FK(users.id)
  title VARCHAR(255) NOT NULL
  description TEXT NULL
  created_at DATETIME NOT NULL
  updated_at DATETIME NOT NULL

steps
  id BIGINT PK
  process_id BIGINT FK(processes.id)
  step_order INT NOT NULL
  title VARCHAR(255) NOT NULL
  instructions TEXT NULL

timers
  id BIGINT PK
  step_id BIGINT FK(steps.id)
  label VARCHAR(128) NOT NULL
  duration_seconds INT NOT NULL

reminders
  id BIGINT PK
  step_id BIGINT FK(steps.id)
  message TEXT NOT NULL
  trigger_offset_seconds INT NOT NULL        -- seconds from step start

technique_cards
  id BIGINT PK
  title VARCHAR(255) NOT NULL
  body TEXT NOT NULL
  tags VARCHAR(512) NULL                     -- comma-separated
  creator_id BIGINT FK(users.id)
  created_at DATETIME NOT NULL

process_executions
  id BIGINT PK
  process_id BIGINT FK(processes.id)
  user_id BIGINT FK(users.id)
  status ENUM('IN_PROGRESS','COMPLETED','ABANDONED') NOT NULL DEFAULT 'IN_PROGRESS'
  current_step_order INT NOT NULL DEFAULT 1
  checkpoint_data JSON NULL                  -- timer states, step state
  last_checkpoint_at DATETIME NULL
  started_at DATETIME NOT NULL
  completed_at DATETIME NULL
```

### Achievement / Attachment

```
achievement_reports
  id BIGINT PK
  title VARCHAR(255) NOT NULL
  period VARCHAR(128) NOT NULL               -- e.g., "2024-Q1"
  responsible_person VARCHAR(128) NOT NULL
  conclusion TEXT NOT NULL
  submitter_id BIGINT FK(users.id)
  status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING'
  reviewer_id BIGINT FK(users.id) NULL
  reviewed_at DATETIME NULL
  created_at DATETIME NOT NULL
  updated_at DATETIME NOT NULL

attachment_versions
  id BIGINT PK
  achievement_id BIGINT FK(achievement_reports.id)
  version INT NOT NULL                       -- auto-increments per achievement
  filename VARCHAR(255) NOT NULL
  file_path VARCHAR(512) NOT NULL
  file_size BIGINT NOT NULL
  mime_type VARCHAR(128) NOT NULL
  uploaded_by BIGINT FK(users.id)
  uploaded_at DATETIME NOT NULL
  UNIQUE KEY (achievement_id, version)
```

### Reporting

```
indicator_definitions
  id BIGINT PK
  name VARCHAR(128) UNIQUE NOT NULL
  description TEXT NULL
  formula VARCHAR(512) NULL                  -- human-readable description
  unit VARCHAR(32) NULL
  created_by BIGINT FK(users.id)
  created_at DATETIME NOT NULL

report_metrics
  id BIGINT PK
  indicator_id BIGINT FK(indicator_definitions.id)
  org_dimension VARCHAR(128) NULL
  time_dimension VARCHAR(32) NOT NULL        -- e.g., "2024-01-15"
  business_dimension VARCHAR(128) NULL
  value DECIMAL(18,4) NOT NULL
  aggregated_at DATETIME NOT NULL

saved_reports
  id BIGINT PK
  creator_id BIGINT FK(users.id)
  name VARCHAR(255) NOT NULL
  filter_config JSON NOT NULL               -- selected indicators, dimensions
  created_at DATETIME NOT NULL

audit_logs
  id BIGINT PK
  actor_id BIGINT FK(users.id) NULL
  action VARCHAR(128) NOT NULL
  entity_type VARCHAR(64) NULL
  entity_id BIGINT NULL
  detail JSON NULL
  ip_address VARCHAR(64) NULL
  created_at DATETIME NOT NULL
  -- NO updated_at, NO deleted_at: append-only
```

### Security / Compliance

```
approval_requests
  id BIGINT PK
  initiator_id BIGINT FK(users.id)
  approver_id BIGINT FK(users.id) NULL      -- set when approved/rejected
  operation_type VARCHAR(128) NOT NULL
  operation_payload JSON NOT NULL
  status ENUM('PENDING','APPROVED','REJECTED','CANCELLED') NOT NULL DEFAULT 'PENDING'
  created_at DATETIME NOT NULL
  resolved_at DATETIME NULL
```

---

## 7.5 Interface Contracts

### Uniform API Response Format

All REST endpoints return:
```json
{
  "code": 200,
  "msg": "success",
  "data": { ... }
}
```

Error responses:
```json
{
  "code": 400,
  "msg": "Human-readable description of the error",
  "data": null
}
```

Validation errors include field-level detail:
```json
{
  "code": 400,
  "msg": "Validation failed",
  "data": {
    "errors": [
      { "field": "barcode", "message": "Barcode already exists" }
    ]
  }
}
```

### Inter-Module Contracts (Internal)

- `NotificationService.send(userId, eventType, title, body, referenceId, referenceType)` — used by inventory, messaging, cooking, achievement, reporting, security modules
- `AuditLogService.log(actorId, action, entityType, entityId, detail)` — used by all mutating operations
- `EncryptionService.encrypt(plaintext): String` / `.decrypt(ciphertext): String` — used by user module for PII fields
- `ApprovalService.submit(initiatorId, operationType, payload): ApprovalRequest` — used for critical operations

### WebSocket Contract

- **Endpoint:** `ws://host:8080/ws` (STOMP)
- **Authentication:** JWT passed as `Authorization` header on initial HTTP upgrade request
- **Subscribe:** `/user/queue/messages` — private message delivery
- **Publish:** `/app/chat.send` — send message
- **Publish:** `/app/chat.recall` — recall message
- **Server broadcast:** `/topic/session.{sessionId}` — group messages

---

## 7.6 State Transitions

### User Account State

```
ACTIVE --[5 failed logins]--> LOCKED
LOCKED --[15 min elapsed + login attempt]--> ACTIVE (counter reset)
ACTIVE --[admin disable]--> DISABLED
DISABLED --[admin enable]--> ACTIVE
```

### Product (SPU) Status

```
DRAFT --[list action]--> LISTED
LISTED --[delist action]--> DELISTED
DELISTED --[list action]--> LISTED
DRAFT/LISTED/DELISTED --[admin delete]--> soft-deleted
```

### Achievement Report Status

```
PENDING --[reviewer approves]--> APPROVED
PENDING --[reviewer rejects]--> REJECTED
APPROVED/REJECTED --[resubmit? N/A — no resubmit in spec]
```

### Approval Request Status

```
PENDING --[different user approves]--> APPROVED → operation executes
PENDING --[different user rejects]--> REJECTED → initiator notified
PENDING --[admin cancels]--> CANCELLED
```

### Message Status (per recipient)

```
SENT --[WebSocket delivery]--> DELIVERED (delivered_at set)
DELIVERED --[recipient opens]--> READ (read_at set)
ANY --[sender recalls within window]--> RECALLED (recalled=true)
```

### Process Execution Status

```
IN_PROGRESS --[all steps complete]--> COMPLETED
IN_PROGRESS --[user abandons]--> ABANDONED
```

---

## 7.7 Failure Path Design

### Auth Module
- Invalid credentials → `{"code": 401, "msg": "Invalid username or password"}`
- Account locked → `{"code": 423, "msg": "Account locked", "data": {"lockout_expires_at": "2024-01-15T10:30:00Z"}}`
- Expired token → `{"code": 401, "msg": "Token expired"}`
- Malformed token → `{"code": 401, "msg": "Invalid token"}`

### Product Module
- Duplicate product code → `{"code": 409, "msg": "Product code already exists"}`
- Duplicate barcode → `{"code": 409, "msg": "SKU barcode already exists"}`
- Invalid category depth → `{"code": 400, "msg": "Category depth cannot exceed 4 levels"}`
- Batch import partial failure → `{"code": 207, "msg": "Partial success", "data": {"succeeded": N, "failed": M, "errors": [...]}}`

### Inventory Module
- Negative stock adjustment → `{"code": 400, "msg": "Adjustment would result in negative stock"}`
- Concurrent update conflict → retry at DB level; if unresolvable → `{"code": 409, "msg": "Concurrent stock update conflict"}`

### Messaging Module
- Oversized image → `{"code": 400, "msg": "Image exceeds 2MB limit"}`
- Invalid image format → `{"code": 400, "msg": "Only JPG and PNG images are accepted"}`
- Recall outside window → `{"code": 400, "msg": "Message can only be recalled within 5 minutes of sending"}`
- Duplicate text (anti-spam) → `{"code": 200, "msg": "Duplicate message suppressed"}` (silent fold, no error)

### Achievement Module
- Missing mandatory field → `{"code": 400, "msg": "Validation failed", "data": {"errors": [...]}}`
- Version rollback attempt → `{"code": 400, "msg": "Attachment versions cannot be rolled back"}`

### Security Module
- Initiator = approver → `{"code": 400, "msg": "Initiator and approver must be different users"}`
- Decryption failure → `{"code": 500, "msg": "Internal error"}` (never expose encryption details)

### Reporting Module
- Unauthorized role → `{"code": 403, "msg": "Access denied"}`
- Empty result → `{"code": 200, "msg": "success", "data": {"items": [], "total": 0}}`
- Scheduler job already running → `{"code": 409, "msg": "Job is already running"}`

---

## 7.8 Security Design

### Authentication
- JWT signed with HMAC-SHA256 using a secret from environment variable `JWT_SECRET`
- Access token expiry: 2 hours
- Refresh token: random UUID stored hashed in DB, expiry 7 days
- All protected endpoints require `Authorization: Bearer <token>` header
- Spring Security `OncePerRequestFilter` validates JWT on each request
- WebSocket handshake interceptor validates JWT on connection upgrade

### Authorization
- Role stored in JWT claims
- Method-level security via `@PreAuthorize("hasRole('ADMIN')")` annotations
- Merchant-scoped queries enforced in service layer (not just controller)
- Dual approval required for: role changes to ADMIN, permission escalations, and any operation marked `@RequiresDualApproval`

### Secrets Management
- All secrets via environment variables; no hardcoded values anywhere
- `.env.example` lists all required variable names
- Encryption key: `FIELD_ENCRYPTION_KEY` (256-bit AES key, base64-encoded)
- JWT secret: `JWT_SECRET`
- DB credentials: `DB_USERNAME`, `DB_PASSWORD`

### Data Isolation
- Single-tenant system; all data isolated by user/merchant via query-level filters
- Merchants can only read/write their own products; enforced in service layer

### Not Exposed
- Raw exception stack traces (only `code` + `msg` returned)
- Password hashes
- Plaintext PII (phone, ID number)
- Internal file paths

---

## 7.9 Logging Strategy

### Always Logged
- Login success and failure (username, IP, timestamp — no password)
- Account lockout events
- All data creation, update, delete operations (entity type, ID, actor)
- Permission changes and dual-approval events
- Scheduled job start, success, failure
- Backup job start, success, failure
- All Report Center access
- Errors and uncaught exceptions

### Log Format (Logback JSON)
```json
{
  "timestamp": "2024-01-15T10:30:00.000Z",
  "level": "INFO",
  "event": "user.login.success",
  "userId": 42,
  "ip": "192.168.1.10",
  "traceId": "abc123"
}
```

### Never Logged
- Passwords (not even hashed)
- JWT tokens or refresh tokens
- Plaintext phone numbers or ID numbers
- Full request bodies containing sensitive fields (use field masking)

---

## 7.10 Docker Execution Contract

### Services

| Service | Image | Host Port | Container Port |
|---------|-------|-----------|----------------|
| `mysql` | mysql:8.0 | 3306 | 3306 |
| `app` | (built from Dockerfile) | 8080 | 8080 |

### docker-compose.yml Structure

```yaml
services:
  mysql:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
      MYSQL_DATABASE: ${MYSQL_DATABASE}
      MYSQL_USER: ${DB_USERNAME}
      MYSQL_PASSWORD: ${DB_PASSWORD}
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5

  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      DB_HOST: mysql
      DB_PORT: 3306
      DB_USERNAME: ${DB_USERNAME}
      DB_PASSWORD: ${DB_PASSWORD}
      MYSQL_DATABASE: ${MYSQL_DATABASE}
      JWT_SECRET: ${JWT_SECRET}
      FIELD_ENCRYPTION_KEY: ${FIELD_ENCRYPTION_KEY}
      BACKUP_DIR: ${BACKUP_DIR}
    volumes:
      - file_storage:/data/files
      - backup_storage:/data/backups
    depends_on:
      mysql:
        condition: service_healthy

volumes:
  mysql_data:
  file_storage:
  backup_storage:
```

### Environment Variables (.env.example)

```
MYSQL_ROOT_PASSWORD=
MYSQL_DATABASE=pet_platform
DB_USERNAME=
DB_PASSWORD=
JWT_SECRET=
FIELD_ENCRYPTION_KEY=
BACKUP_DIR=/data/backups
```

### Startup Guarantee
`docker compose up` → MySQL starts and passes health check → App starts → Flyway runs migrations → App ready on port 8080. Zero manual steps required.

---

## 7.11 Testing Strategy

### Unit Tests (`src/test/java/com/petplatform/unit/`)
- All business logic and state transition methods
- Password validation, lockout counter, lockout expiry
- JWT generation and parsing
- Category depth enforcement
- Batch import row validation
- IM duplicate detection (10-second window), image fingerprint comparison
- Attachment version increment logic
- Report dimension filter logic
- Encryption round-trip (encrypt → decrypt → equal)
- Dual-approval initiator ≠ approver validation

### API/Integration Tests (`src/test/java/com/petplatform/api/`)
- Real HTTP calls via RestAssured against a running Spring Boot test context with embedded or test-container MySQL
- Every endpoint in `api-spec.md` has at least one positive test and at least one negative test
- End-to-end flows: full login → create product → list product → query
- WebSocket integration test: connect → send → receive → recall
- Scheduled job trigger endpoint test

### Coverage Target
- ≥ 90% meaningful behavioral coverage across all modules
- Branch coverage tracked; all conditionals exercised

### `run_tests.sh`
```bash
#!/bin/bash
set -e
cd repo/pet-platform-api
mvn clean test -Dspring.profiles.active=test
echo "All tests passed."
```

---

## 7.12 Documentation and README Plan

### README.md Contents
- Project name and one-paragraph description
- Prerequisites: Docker, Docker Compose
- Startup: `docker compose up --build`
- Service URLs: API at `http://localhost:8080`, WebSocket at `ws://localhost:8080/ws`
- Default admin credentials (dev only, configurable via env)
- Test command: `./run_tests.sh`
- Environment variable reference (link to `.env.example`)
- Module overview (brief list)
- API spec location: `docs/api-spec.md`
