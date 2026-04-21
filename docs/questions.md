# questions.md
## Ambiguity Resolution — Pet Supplies Trading and Cooking Practice Management Platform


---

**Question 1:** What is the JWT token expiry duration, and is token refresh supported?

**Assumption:** Access token expires after 2 hours. A refresh token with 7-day expiry is issued at login. A `/api/auth/refresh` endpoint accepts the refresh token and issues a new access token.

**Solution:** Store refresh tokens in a DB table with expiry and revocation flag. On logout, revoke the refresh token. Access token is stateless (validated by signature + expiry only).

---

**Question 2:** What is the allowed time window for recalling a sent IM message?

**Assumption:** Messages can be recalled within 5 minutes of sending (a common industry default).

**Solution:** On recall request, check `sent_at` + 5 minutes against current time. If outside window, return 400 with reason. After recall, message content is replaced with a "message recalled" placeholder visible to all session participants.

---

**Question 3:** The prompt says "accounts are locked for 15 minutes after 5 consecutive failed login attempts." Does "consecutive" mean the counter resets after a successful login, or does it mean any 5 failures within a rolling time window?

**Assumption:** "Consecutive" means the counter resets to zero on any successful login. Failed attempts accumulate until either a success or lockout occurs.

**Solution:** Maintain `failed_attempts` (integer) and `last_failed_at` (timestamp) on the user record. Increment on each failure. Reset to 0 on successful login. Trigger lockout when `failed_attempts` reaches 5.

---

**Question 4:** Can stock levels go negative (e.g., due to manual adjustment)? Or must stock always be ≥ 0?

**Assumption:** Stock cannot go below 0. Manual adjustment that would result in negative stock is rejected with a 400 error and a clear message.

**Solution:** Validate that `current_stock + adjustment_delta >= 0` before applying. Return 400 if not satisfied.

---

**Question 5:** What is the file format for batch product import? (CSV, Excel, a specific template?)

**Assumption:** Both CSV and Excel (.xlsx) formats are supported. A downloadable import template is provided via a dedicated endpoint.

**Solution:** Use Apache POI for Excel and OpenCSV for CSV. Provide `GET /api/products/import-template` to download the template. Batch import endpoint accepts multipart file upload, auto-detects format by extension.

---

**Question 6:** For the dual-approval workflow, what happens if the second approver does not act within a given time period? Is there a timeout or escalation?

**Assumption:** No automatic timeout or escalation is defined. Approval requests remain pending indefinitely until acted upon. Admins can view and manually cancel pending approvals.

**Solution:** `ApprovalRequest` records carry status: `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`. Admin can cancel via `DELETE /api/admin/approvals/{id}`. No automatic expiry is implemented.

---

**Question 7:** For category deletion — if a category has child categories or assigned products, should deletion be blocked or cascaded?

**Assumption:** Deletion is blocked if the category has any children or any assigned products. The system returns a 400 with a descriptive error listing the blocking dependents.

**Solution:** Before deletion, query for child categories and products in category. If any exist, return 400 with counts. No cascade delete.

---

**Question 8:** What does "custom reports" mean exactly? Can users define their own indicator combinations and filters via the UI, or is "custom" a fixed set of configurable report templates?

**Assumption:** "Custom reports" means users can select from defined indicator definitions, apply dimension filters (org, time range, business unit), and save the resulting query configuration as a named report. They cannot define new indicator formulas via the UI — that is admin-only via Indicator Definitions.

**Solution:** A `SavedReport` entity stores the filter/indicator selection. Users POST to `/api/reports/saved` to create, and GET to retrieve. Execution runs the query against Report Metrics on demand.

---

**Question 9:** For the cooking checkpoint — the prompt says "progress saved every 30 seconds or on step changes." Is this a server-side scheduled save, or does the client push state updates to the server?

**Assumption:** The client periodically POSTs checkpoint updates to the server every 30 seconds (client-driven), and also on every step transition. The server does not independently poll or push; it receives and persists what the client sends.

**Solution:** `PUT /api/cooking/executions/{id}/checkpoint` accepts current step index and timer states. The 30-second interval is enforced by the client application. Server simply persists the latest state (upsert on execution ID).

---

**Question 10:** The prompt states "message retention period of 180 days." Does this mean messages are hard-deleted after 180 days, or soft-deleted (marked and hidden but retained in DB)?

**Assumption:** Messages are soft-deleted (a `deleted_at` timestamp is set). Soft-deleted messages are excluded from all queries. Physical purge is a separate, infrequent maintenance operation outside the scope of this service.

**Solution:** A scheduled daily job sets `deleted_at = now()` for all messages where `sent_at < now() - 180 days` and `deleted_at IS NULL`. Queries filter `WHERE deleted_at IS NULL`.

---

**Question 11:** For achievement attachment uploads — what file types and maximum sizes are permitted?

**Assumption:** Attachments support PDF, Word (.docx), Excel (.xlsx), and image files (JPG, PNG). Maximum size per attachment is 20 MB.

**Solution:** Validate MIME type and extension on upload. Reject with 400 if type or size is invalid. Store file in local filesystem under `/data/attachments/{achievement_id}/v{version}/`. Record path, size, and original filename in DB.

---

**Question 12:** The prompt mentions four roles: admin, merchant, buyer, and reviewer. Are these mutually exclusive, or can one user account hold multiple roles simultaneously?

**Assumption:** Each user account has exactly one role at a time. Role changes require a separate admin action and are logged in the audit trail.

**Solution:** `User` table has a single `role` column (enum or FK). Role changes are treated as a critical operation requiring dual approval if the target role is `ADMIN`.

---

**Question 13:** What scope does "Merchant Operator" have within the Report Center? The prompt says "role-based access" but does not specify which reports a merchant can see.

**Assumption:** Merchants can only access reports scoped to their own organization/store (i.e., their own product sales metrics, their own inventory reports). They cannot see platform-wide aggregates or other merchants' data.

**Solution:** Report queries for merchant role automatically apply an org-scope filter matching the requesting user's merchant organization ID. Attempts to query outside their org scope return 403.

---

**Question 14:** For IM sessions — are sessions one-on-one only (two participants), or can group sessions exist?

**Assumption:** Both one-on-one and group sessions are supported, as the prompt only says "session establishment" without restricting participant count. Group sessions have a creator and multiple participants.

**Solution:** `im_session` has a type field (`ONE_ON_ONE`, `GROUP`). `im_session_participant` is a join table. For ONE_ON_ONE, enforce exactly 2 participants. For GROUP, allow 2–N participants.

---

**Question 15:** For the local backup strategy — is this implemented as part of the application itself (scheduled job calls mysqldump), or is it documented as an infrastructure responsibility outside the app?

**Assumption:** The application includes a scheduled shell script invocation for mysqldump (full daily + incremental hourly). The scripts are included in the project repo. Actual backup destination is a local directory configurable via environment variable.

**Solution:** `backup.sh` and `incremental_backup.sh` are included in the repo. The Spring Boot scheduler invokes them via `ProcessBuilder` at the configured cron times. Backup output directory is set via `BACKUP_DIR` env variable. Retention cleanup (>30 days) is handled within the script.

---

*This document must be confirmed before architecture finalization and development begins.*
