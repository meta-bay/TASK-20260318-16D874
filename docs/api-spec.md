# docs/api-spec.md
## API Specification
### Pet Supplies Trading and Cooking Practice Management Platform

**Base URL:** `http://localhost:8080/api`
**WebSocket:** `ws://localhost:8080/ws` (STOMP)
**Auth:** All `/api/**` endpoints except `/auth/login` and `/auth/refresh` require `Authorization: Bearer <token>`.

> Current implementation status: **Modules 2-13 are implemented in the current backend baseline**. Endpoint coverage follows this spec, including auth, users, category/brand/attribute, product/inventory, messaging, notifications, cooking, achievement, reporting, admin/security, and scheduler trigger APIs.

**Uniform Response Envelope:**
```json
{ "code": 200, "msg": "success", "data": { ... } }
```
Error responses follow the same shape with appropriate `code` and `msg`.

---

## Auth Endpoints

### POST /auth/login

**Description:** Authenticate with username and password. Returns JWT access token and refresh token.

**Auth required:** No

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| username | string | Yes | Account username |
| password | string | Yes | Min 8 chars, must contain letters and numbers |

**Success response:** HTTP 200
```json
{
  "code": 200,
  "msg": "success",
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "uuid-string",
    "expiresIn": 7200,
    "tokenType": "Bearer"
  }
}
```

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Missing or malformed request body |
| 401 | Invalid username or password |
| 423 | Account locked; body includes `lockout_expires_at` |

---

### POST /auth/refresh

**Description:** Exchange a valid refresh token for a new access token.

**Auth required:** No

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| refreshToken | string | Yes | Refresh token from login response |

**Success response:** HTTP 200
```json
{
  "code": 200,
  "msg": "success",
  "data": { "accessToken": "eyJ...", "expiresIn": 7200, "tokenType": "Bearer" }
}
```

**Error responses:**
| Code | Condition |
|------|-----------|
| 401 | Invalid, expired, or revoked refresh token |

---

### POST /auth/logout

**Description:** Invalidate current access token via token blacklist and optionally revoke a refresh token.

**Auth required:** Yes

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| refreshToken | string | No | Refresh token to revoke |

**Success response:** HTTP 200
```json
{ "code": 200, "msg": "success", "data": null }
```

---

### GET /auth/me

**Description:** Get authenticated user identity from validated JWT claims.

**Auth required:** Yes

**Success response:** HTTP 200
```json
{
  "code": 200,
  "msg": "success",
  "data": { "id": 1, "username": "alice", "role": "ADMIN" }
}
```

**Error responses:**
| Code | Condition |
|------|-----------|
| 401 | Missing or invalid bearer token |
| 401 | Expired bearer token |

---

## User Endpoints

> Module 3 implementation status: implemented and verified.

### GET /users/me

**Description:** Get the authenticated user's profile.

**Auth required:** Yes (any role)

**Success response:** HTTP 200
```json
{
  "code": 200, "msg": "success",
  "data": { "id": 1, "username": "alice", "role": "MERCHANT", "createdAt": "2024-01-01T00:00:00Z" }
}
```

---

### GET /users

**Description:** List all users. Admin only.

**Auth required:** Yes — ADMIN

**Query params:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| role | string | No | Filter by role |
| username | string | No | Username keyword search |
| page | int | No | Page number (default 0) |
| size | int | No | Page size (default 20) |

**Success response:** HTTP 200 — paginated list of user objects

**Error responses:**
| Code | Condition |
|------|-----------|
| 403 | Non-admin access |

---

### POST /users

**Description:** Create a new user account. Admin only.

**Auth required:** Yes — ADMIN

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| username | string | Yes | Unique username |
| password | string | Yes | Min 8 chars, alphanumeric |
| role | string | Yes | ADMIN, MERCHANT, BUYER, or REVIEWER |
| phone | string | No | Will be encrypted at rest |

**Success response:** HTTP 201
```json
{
  "code": 201,
  "msg": "User created",
  "data": { "id": 42, "username": "alice", "role": "MERCHANT", "createdAt": "2024-01-01T00:00:00Z" }
}
```

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Validation failure (password too short, invalid role) |
| 403 | Non-admin access |
| 409 | Username already exists |

---

### PUT /users/{id}

**Description:** Update user details. Admin only. Role changes to ADMIN require dual approval.

**Auth required:** Yes — ADMIN

**Request body:** Same fields as POST, all optional.

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Validation failure |
| 403 | Non-admin access |
| 404 | User not found |
| 409 | Username conflict |

---

### DELETE /users/{id}

**Description:** Soft-delete a user. Admin only.

**Auth required:** Yes — ADMIN

**Error responses:**
| Code | Condition |
|------|-----------|
| 403 | Non-admin |
| 404 | User not found |

---

### GET /users/roles

**Description:** Enumerate supported role values.

**Auth required:** Yes — ADMIN

**Success response:** HTTP 200
```json
{
  "code": 200,
  "msg": "success",
  "data": { "roles": ["ADMIN", "MERCHANT", "BUYER", "REVIEWER"] }
}
```

---

## Category Endpoints

### GET /categories

**Description:** Get the full category tree.

**Auth required:** Yes (any role)

**Success response:** HTTP 200 — nested tree structure
```json
{
  "code": 200, "msg": "success",
  "data": [
    { "id": 1, "name": "Pet Food", "depth": 1, "children": [
      { "id": 2, "name": "Dog Food", "depth": 2, "children": [] }
    ]}
  ]
}
```

---

### POST /categories

**Description:** Create a category. Admin or Merchant.

**Auth required:** Yes — ADMIN or MERCHANT

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| name | string | Yes | Category name |
| parentId | long | No | Parent category ID; null = root |

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Depth would exceed 4 levels |
| 404 | Parent category not found |
| 409 | Duplicate name under same parent |

---

### PUT /categories/{id}

**Description:** Update a category name or sort order.

**Auth required:** Yes — ADMIN or MERCHANT

---

### DELETE /categories/{id}

**Description:** Delete a category. Blocked if it has children or assigned products.

**Auth required:** Yes — ADMIN

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Category has children or assigned products |
| 404 | Category not found |

---

## Brand Endpoints

### GET /brands

**Description:** List all brands.

**Auth required:** Yes (any role)

---

### POST /brands

**Description:** Create a brand.

**Auth required:** Yes — ADMIN or MERCHANT

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| name | string | Yes | Unique brand name |
| description | string | No | Description |

**Error responses:**
| Code | Condition |
|------|-----------|
| 409 | Brand name already exists |

---

### PUT /brands/{id} / DELETE /brands/{id}

**Description:** Update or delete a brand. Deletion blocked if brands are assigned to products.

**Auth required:** Yes — ADMIN

---

## Attribute Endpoints

### GET /attributes

**Description:** List attribute definitions with their possible values.

**Auth required:** Yes (any role)

---

### POST /attributes

**Description:** Create an attribute definition.

**Auth required:** Yes — ADMIN or MERCHANT

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| name | string | Yes | Attribute name (e.g., "Size") |
| type | string | Yes | TEXT, ENUM, or NUMBER |
| values | array | No | List of possible values (for ENUM type) |

---

### POST /attributes/{id}/values

**Description:** Add a value to an ENUM attribute.

**Auth required:** Yes — ADMIN or MERCHANT

---

## Product (SPU/SKU) Endpoints

### GET /products

**Description:** List products with filters.

**Auth required:** Yes (any role)

**Query params:**
| Field | Type | Description |
|-------|------|-------------|
| categoryId | long | Filter by category (includes sub-categories) |
| brandId | long | Filter by brand |
| status | string | LISTED, DELISTED, DRAFT |
| keyword | string | Name search |
| page | int | Default 0 |
| size | int | Default 20 |

**Success response:** HTTP 200 — paginated list of SPU summaries

---

### GET /products/{id}

**Description:** Get SPU detail including SKUs.

**Auth required:** Yes (any role)

**Success response:** HTTP 200 — full SPU with nested SKUs and attribute values

---

### POST /products

**Description:** Create a new SPU. Merchant or Admin only.

**Auth required:** Yes — MERCHANT or ADMIN

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| productCode | string | Yes | Unique product code |
| name | string | Yes | Product name |
| description | string | No | |
| categoryId | long | Yes | |
| brandId | long | Yes | |

**Error responses:**
| Code | Condition |
|------|-----------|
| 409 | Product code already exists |

---

### PUT /products/{id}

**Description:** Update SPU details.

**Auth required:** Yes — owning MERCHANT or ADMIN

**Error responses:**
| Code | Condition |
|------|-----------|
| 403 | Not the product owner |
| 404 | Product not found |

---

### PUT /products/{id}/status

**Description:** List or delist a product.

**Auth required:** Yes — owning MERCHANT or ADMIN

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| status | string | Yes | LISTED or DELISTED |

---

### POST /products/{spuId}/skus

**Description:** Create a SKU under an SPU.

**Auth required:** Yes — owning MERCHANT or ADMIN

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| barcode | string | Yes | Unique barcode |
| price | decimal | Yes | |
| stock | int | Yes | Initial stock |
| alertThreshold | int | No | Default 10 |
| attributeValues | array | No | [{attributeId, valueId}] |

**Error responses:**
| Code | Condition |
|------|-----------|
| 409 | Barcode already exists |

---

### PUT /products/skus/{skuId}

**Description:** Update a SKU.

**Auth required:** Yes — owning MERCHANT or ADMIN

---

### POST /products/import

**Description:** Batch import products from CSV or Excel file.

**Auth required:** Yes — MERCHANT or ADMIN

**Request:** `multipart/form-data` with `file` field (CSV or .xlsx)

**Success response:** HTTP 207 (partial content) or 200
```json
{
  "code": 207, "msg": "Partial success",
  "data": { "succeeded": 48, "failed": 2, "errors": [
    { "row": 5, "field": "barcode", "message": "Barcode already exists" }
  ]}
}
```

---

### GET /products/export

**Description:** Export products to CSV.

**Auth required:** Yes — MERCHANT or ADMIN

**Query params:** Same filters as GET /products

**Success response:** HTTP 200 with `Content-Type: text/csv`, file download

---

### GET /products/import-template

**Description:** Download the import template file.

**Auth required:** Yes — MERCHANT or ADMIN

**Success response:** HTTP 200 with Excel template file

---

## Inventory Endpoints

### GET /products/skus/{skuId}/inventory

**Description:** Get current stock level and alert threshold for a SKU.

**Auth required:** Yes — MERCHANT or ADMIN

---

### POST /products/skus/{skuId}/inventory/adjust

**Description:** Manually adjust stock level.

**Auth required:** Yes — MERCHANT or ADMIN

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| delta | int | Yes | Positive = stock in, negative = stock out |
| reason | string | No | Reason for adjustment |

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Adjustment would result in negative stock |

---

### GET /products/skus/{skuId}/inventory/logs

**Description:** Get inventory adjustment history for a SKU (paginated).

**Auth required:** Yes — MERCHANT or ADMIN

---

### PUT /products/skus/{skuId}/inventory/threshold

**Description:** Configure the alert threshold for a SKU.

**Auth required:** Yes — owning MERCHANT or ADMIN

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| threshold | int | Yes | Alert fires when stock ≤ this value |

---

## Instant Messaging Endpoints

### POST /im/sessions

**Description:** Create a new IM session.

**Auth required:** Yes (any role)

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| type | string | Yes | ONE_ON_ONE or GROUP |
| participantIds | array | Yes | User IDs to include (excludes self) |

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | ONE_ON_ONE with ≠ 1 other participant |

---

### GET /im/sessions

**Description:** List IM sessions for the authenticated user.

**Auth required:** Yes (any role)

---

### GET /im/sessions/{sessionId}/messages

**Description:** Get paginated message history for a session.

**Auth required:** Yes — must be a session participant

**Query params:** `page`, `size`, `before` (message ID cursor)

---

### PUT /im/messages/{messageId}/read

**Description:** Mark a message as read.

**Auth required:** Yes (any role)

**Success response:** HTTP 200

---

### DELETE /im/messages/{messageId}

**Description:** Recall a sent message (within 5-minute window).

**Auth required:** Yes — message sender only

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Outside 5-minute recall window |
| 403 | Not the sender |

---

### WebSocket (STOMP)

**Connect:** `ws://localhost:8080/ws`
Headers: `Authorization: Bearer <token>`

**Subscribe to receive messages:**
`/user/queue/messages`

**Send text message:** SEND to `/app/chat.send`
```json
{ "sessionId": 1, "type": "TEXT", "content": "Hello!" }
```

**Send image message:** SEND to `/app/chat.send`
```json
{ "sessionId": 1, "type": "IMAGE", "base64Data": "...", "mimeType": "image/jpeg" }
```

**Recall message:** SEND to `/app/chat.recall`
```json
{ "messageId": 42 }
```

**Incoming message frame:**
```json
{
  "id": 99, "sessionId": 1, "senderId": 2, "type": "TEXT",
  "content": "Hello!", "sentAt": "2024-01-15T10:00:00Z", "recalled": false
}
```

---

## Notification Endpoints

### GET /notifications

**Description:** Get notifications for the authenticated user.

**Auth required:** Yes (any role)

**Query params:**
| Field | Type | Description |
|-------|------|-------------|
| unread | boolean | Filter to unread only |
| page | int | Default 0 |
| size | int | Default 20 |

**Success response:** HTTP 200 — paginated notification list

---

### PUT /notifications/{id}/read

**Description:** Mark a notification as read.

**Auth required:** Yes — recipient only

---

### PUT /notifications/read-all

**Description:** Mark all notifications as read.

**Auth required:** Yes (any role)

---

## Cooking Process Endpoints

### GET /cooking/processes

**Description:** List cooking processes accessible to the user.

**Auth required:** Yes (any role)

---

### POST /cooking/processes

**Description:** Create a new process.

**Auth required:** Yes (any role)

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| title | string | Yes | Process title |
| description | string | No | |
| steps | array | No | Array of step objects |

**Step object:**
```json
{ "stepOrder": 1, "title": "Preheat", "instructions": "...",
  "timers": [{ "label": "Preheat timer", "durationSeconds": 600 }],
  "reminders": [{ "message": "Check temperature", "triggerOffsetSeconds": 300 }] }
```

---

### GET /cooking/processes/{id}

**Description:** Get process with full steps, timers, and reminders.

**Auth required:** Yes (any role)

---

### PUT /cooking/processes/{id}

**Description:** Update a process.

**Auth required:** Yes — creator or ADMIN

---

### DELETE /cooking/processes/{id}

**Description:** Delete a process.

**Auth required:** Yes — creator or ADMIN

---

### POST /cooking/processes/{processId}/steps

**Description:** Add a step to a process.

**Auth required:** Yes — creator or ADMIN

---

### POST /cooking/executions

**Description:** Start executing a process.

**Auth required:** Yes (any role)

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| processId | long | Yes | Process to execute |

**Success response:** HTTP 201 — execution record with ID

---

### PUT /cooking/executions/{id}/checkpoint

**Description:** Save execution checkpoint (called every 30 seconds by client and on step changes).

**Auth required:** Yes — execution owner

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| currentStepOrder | int | Yes | Current step index |
| timerStates | array | No | [{timerId, remainingSeconds, running}] |

---

### PUT /cooking/executions/{id}/complete

**Description:** Mark execution as completed.

**Auth required:** Yes — execution owner

---

### GET /cooking/executions/{id}

**Description:** Get execution state (for resume).

**Auth required:** Yes — execution owner

---

### GET /cooking/technique-cards

**Description:** List technique cards (filterable by tags).

**Auth required:** Yes (any role)

**Query params:** `tag` (string, filter), `page`, `size`

---

### POST /cooking/technique-cards

**Description:** Create a technique card.

**Auth required:** Yes (any role)

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| title | string | Yes | |
| body | string | Yes | |
| tags | array | No | Tag strings |

---

## Achievement Endpoints

### GET /achievements

**Description:** List achievement reports.

**Auth required:** Yes (any role — filtered by role: reviewers see all, others see own)

**Query params:** `status` (PENDING/APPROVED/REJECTED), `page`, `size`

---

### POST /achievements

**Description:** Create an achievement report.

**Auth required:** Yes (any role)

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| title | string | Yes | |
| period | string | Yes | e.g., "2024-Q1" |
| responsiblePerson | string | Yes | |
| conclusion | string | Yes | |

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Any mandatory field missing |

---

### GET /achievements/{id}

**Description:** Get a specific achievement report with all attachment versions.

**Auth required:** Yes (submitter, reviewer, or admin)

---

### PUT /achievements/{id}/review

**Description:** Submit a review decision for an achievement.

**Auth required:** Yes — REVIEWER or ADMIN

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| status | string | Yes | APPROVED or REJECTED |
| comment | string | No | Review comment |

**Error responses:**
| Code | Condition |
|------|-----------|
| 403 | Not a reviewer or admin |

---

### POST /achievements/{id}/attachments

**Description:** Upload an attachment to an achievement. Automatically increments version.

**Auth required:** Yes — submitter or admin

**Request:** `multipart/form-data` with `file` field

**Success response:** HTTP 201
```json
{ "code": 201, "msg": "Attachment uploaded", "data": { "version": 2, "attachmentId": 99 } }
```

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Invalid file type or exceeds 20MB |

---

### GET /achievements/{id}/attachments

**Description:** List all attachment versions for an achievement.

**Auth required:** Yes (submitter, reviewer, or admin)

---

### GET /achievements/{id}/attachments/{version}/download

**Description:** Download a specific attachment version.

**Auth required:** Yes (submitter, reviewer, or admin)

---

### GET /achievements/{id}/export/certificate

**Description:** Export a completion certificate template populated with report data.

**Auth required:** Yes — ADMIN or REVIEWER

**Success response:** HTTP 200 with file download (PDF or Word)

---

## Reporting Center Endpoints

### GET /reports/indicators

**Description:** List indicator definitions.

**Auth required:** Yes — ADMIN or REVIEWER

---

### POST /reports/indicators

**Description:** Create an indicator definition.

**Auth required:** Yes — ADMIN only

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| name | string | Yes | Unique indicator name |
| description | string | No | |
| formula | string | No | Human-readable formula description |
| unit | string | No | e.g., "count", "%" |

---

### PUT /reports/indicators/{id} / DELETE /reports/indicators/{id}

**Auth required:** Yes — ADMIN only

---

### GET /reports/metrics

**Description:** Query aggregated report metrics.

**Auth required:** Yes — ADMIN, REVIEWER, or MERCHANT (merchant sees own org only)

**Query params:**
| Field | Type | Description |
|-------|------|-------------|
| indicatorId | long | Filter by indicator |
| orgDimension | string | Organization filter |
| businessDimension | string | Business unit filter |
| dateFrom | string | Start date (YYYY-MM-DD) |
| dateTo | string | End date (YYYY-MM-DD) |
| drillDown | string | Sub-dimension field to group by |

**Success response:** HTTP 200 — list of metric data points

---

### GET /reports/saved

**Description:** List saved report configurations for the user.

**Auth required:** Yes — ADMIN, REVIEWER, or MERCHANT

---

### POST /reports/saved

**Description:** Save a report configuration.

**Auth required:** Yes — ADMIN, REVIEWER, or MERCHANT

**Request body:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| name | string | Yes | Report name |
| filterConfig | object | Yes | Indicators + dimension filters |

---

### GET /reports/saved/{id}/run

**Description:** Execute a saved report and return results.

**Auth required:** Yes — report owner, ADMIN, or REVIEWER

---

### GET /reports/export

**Description:** Export report data to CSV or Excel.

**Auth required:** Yes — ADMIN, REVIEWER, or MERCHANT (own org)

**Query params:** Same as GET /reports/metrics, plus `format` (csv or xlsx)

**Success response:** HTTP 200 with file download

---

## Admin / Security Endpoints

### GET /admin/approvals

**Description:** List all pending dual-approval requests.

**Auth required:** Yes — ADMIN

---

### POST /admin/approvals/{id}/approve

**Description:** Approve a pending dual-approval request.

**Auth required:** Yes — ADMIN (must not be the initiator)

**Error responses:**
| Code | Condition |
|------|-----------|
| 400 | Approver is the same user as initiator |
| 404 | Approval request not found |
| 409 | Request already resolved |

---

### POST /admin/approvals/{id}/reject

**Description:** Reject a dual-approval request.

**Auth required:** Yes — ADMIN (must not be the initiator)

---

### DELETE /admin/approvals/{id}

**Description:** Cancel a pending approval request.

**Auth required:** Yes — ADMIN

---

### GET /admin/audit-logs

**Description:** Query audit logs with filters.

**Auth required:** Yes — ADMIN only

**Query params:** `actorId`, `action`, `entityType`, `dateFrom`, `dateTo`, `page`, `size`

---

### POST /admin/jobs/{jobName}/trigger

**Description:** Manually trigger a scheduled job.

**Auth required:** Yes — ADMIN only

**Path params:** `jobName` — one of `report-aggregation`, `message-cleanup`, `backup-full`, `backup-incremental`

**Error responses:**
| Code | Condition |
|------|-----------|
| 404 | Unknown job name |
| 409 | Job is already running |

---

## Health

### GET /actuator/health

**Description:** Application health check.

**Auth required:** No

**Success response:** HTTP 200
```json
{ "status": "UP" }
```
