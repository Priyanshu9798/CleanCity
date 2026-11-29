# CleanCity Backend

Java 21 Spring Boot 4.0.10 backend foundation. Implemented slices include MySQL-backed identity, CSRF-protected session login/logout, citizen registration and email verification, public municipality/ward lookup, citizen-owned address CRUD, manager-configured collection capacity, citizen pickup booking, worker applications and manager approval, pickup dispatch, worker shifts and evidence-backed collection completion, and secure administrator provisioning. The frontend now connects to the implemented identity, profile/address, pickup, worker application, dispatch, collection and administrator-invitation endpoints; workflows without matching endpoints remain local demo-only.

## Requirements

- Java 21 or newer
- Docker Engine with Docker Compose (Docker Desktop is supported), for local MySQL, Redis, LocalStack S3 and Mailpit services

The Maven wrapper is included, so a separate Maven installation is not required.

## Developer handover

See [DEVELOPER-LOG.md](DEVELOPER-LOG.md) for the chronological build record: project setup, why dependencies were chosen, file creation order, endpoint/security decisions, test commands, blockers and next steps. Update that log with every implementation batch.

See the [deployment runbook](DEPLOYMENT-RUNBOOK.md) for the Vercel/Render target topology, cloud configuration sequence, secret names and production gates. The runbook is a rollout guide, not a claim that demo-only workflows or realtime delivery are already production-ready.

## Run locally with Docker Compose

1. Copy `.env.example` to `.env`.
2. Replace every placeholder in `.env` with unique local-only passwords and a random `COLLECTION_OTP_HASH_SECRET` of at least 32 bytes. Do not commit `.env`. If host ports are already in use, change the corresponding `*_HOST_PORT` settings; keep `PUBLIC_API_URL` matched to the backend port.
3. From this directory, run `docker compose up --build`.
4. Check `http://localhost:8080/api/health` or `http://localhost:8080/actuator/health`.
5. Open `http://localhost:8025` to read verification email delivered to the local Mailpit inbox.
6. LocalStack's S3 API and health endpoint are at `http://localhost:4566`; Redis and LocalStack are bound to loopback only.
7. Stop with `Ctrl+C`; run `docker compose down` to stop containers. Named database, Redis and LocalStack volumes are retained.

The API is available at `http://localhost:8080/api` when using Compose (host port 8080 maps to the backend's default port 9090; update the URL if `BACKEND_HOST_PORT` changes). All published service ports are bound to loopback. A direct local Maven run listens on `http://localhost:9090/api` unless `PORT` is set. The Vite development origin defaults to `http://localhost:5173`.

## Build and test without Docker

In PowerShell, set `JAVA_HOME` if needed and configure a reachable MySQL 8 instance, Redis, SMTP, and S3-compatible storage. Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PASSWORD`, `S3_ENDPOINT`, `S3_REGION`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET`, `S3_CREATE_BUCKET`, `COLLECTION_OTP_HASH_SECRET` (at least 32 bytes), and email settings for that environment. Then run:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

Tests use MVC and mocked service/repository boundaries and do not require a running MySQL server. Live migration and database integration tests still need Docker/MySQL.

## Session and security notes

- Production sessions are intended to use Spring Session JDBC; session identifiers are opaque cookies, not JWTs.
- Before login, call `GET /api/auth/csrf` with cookies enabled; send the returned token in the returned header on unsafe requests. The CSRF token is stored in the server session.
- `POST /api/auth/login` accepts `{"email":"...","password":"..."}` and returns `{"id":"...","name":"...","email":"...","role":"CITIZEN","municipalityId":1,"wardId":48}`. A successful login establishes the `CCSESSION` HttpOnly cookie.
- `GET /api/users/me` returns the authenticated user. `POST /api/auth/logout` invalidates the session and returns `204 No Content`.
- `POST /api/auth/forgot-password` accepts `{"email":"..."}` and returns a generic 202 anti-enumeration response.
- `POST /api/auth/reset-password` accepts `{"token":"...","newPassword":"..."}` and invalidates existing sessions after a successful reset.
- `POST /api/users/me/delete-request` accepts `{"reason":"..."}` and creates a pending deletion review for the authenticated account; it does not erase the account immediately.
- Citizen complaints use `POST /api/complaints`, `GET /api/complaints/mine`, `GET /api/complaints/{id}`, `GET /api/complaints/nearby?lat=&lng=&category=`, and owner actions `/upvote`, `/reopen`, `/remind`, `/rating`. Upvotes are unique per citizen/complaint and owner/rating/reopen/reminder transitions are server-validated.
- `PUT /api/users/me` updates only the signed-in user's name and optional 10-digit phone using `{"name":"Example Citizen","phone":"9876543210"}`; send `phone` as `null` or an empty string to clear it. Email, role and municipal assignment cannot be changed through self-service. Phone numbers are not verified and must not be used for authentication or security recovery.
- `POST /api/users/me/change-password` accepts `{"currentPassword":"...","newPassword":"..."}` and returns `204 No Content`. The current password is required; the new password must be at least 8 characters and no more than 72 UTF-8 bytes for BCrypt. The current session ID is rotated and other sessions for the account are invalidated.
- `POST /api/auth/register` accepts citizen fields `name`, `email`, `password`, `municipalityId`; account role and status are assigned by the server.
- `POST /api/auth/register-worker` accepts `name`, `email`, `password`, `municipalityId`, `wardId` and `reference`. The ward must belong to the selected municipality. It returns the same generic 202 response used for citizen registration. Email verification moves the worker application into the manager review queue; it does not activate the worker account.
- `GET /api/auth/verify-email?token=...` consumes a single-use token. `POST /api/auth/resend-verification` accepts `{"email":"..."}` and returns the same generic response for unknown, verified and pending addresses.
- A verified worker with a pending application can sign in only to view `GET /api/worker/application`; `PUT /api/worker/application` resubmits the `reference` only when a manager requested more information. A rejected worker can still view the decision but cannot resubmit unless a manager requests information.
- `GET /api/admin/approvals?status={PENDING|NEEDS_INFO|ACTIVE|REJECTED}&page=0&size=20` lists verified applications visible within the manager's tenant scope. `SUPER_ADMIN` is global, `CITY_ADMIN` is limited to their municipality, and `WARD_OFFICER` to their assigned ward. Unverified applicants are not exposed in the queue.
- `POST /api/admin/approvals/{id}/approve` activates the verified worker account. `POST /api/admin/approvals/{id}/reject` and `POST /api/admin/approvals/{id}/info` require `{"reason":"..."}`; requesting information allows the applicant to update `reference` and return to the pending queue. Decisions and lifecycle transitions are stored in the application event history.
- `GET /api/admin/requests?status=&date=YYYY-MM-DD&wardId=&page=0&size=20` lists pickup requests in the manager's municipality/ward scope, including the citizen name and delivery address needed for dispatch. `GET /api/admin/workers?wardId=&page=0&size=20` lists only active, verified workers in that scope.
- Managers move pickups through `PATCH /api/admin/requests/{id}/approve` (PENDING → APPROVED), `/schedule` (APPROVED → SCHEDULED), then `/assign` with `{"workerId":"..."}`. Only active, verified workers assigned to the pickup's exact municipality and ward are eligible. A not-yet-started assignment can be reassigned; retries assigning the same worker do not create duplicate history events. All changes are transactional and audited.
- Active workers view only their assigned tasks for a date with `GET /api/worker/tasks?date=YYYY-MM-DD` (date defaults to today). `PATCH /api/worker/tasks/{id}/on-the-way` and `/arrived` enforce the ordered ASSIGNED → ON_THE_WAY → ARRIVED transitions. `PATCH /api/worker/tasks/{id}/fail` accepts `{"reason":"..."}`, records the reason and releases the reserved slot capacity atomically. Workers cannot access tasks assigned to another worker.
- Workers read their own shift state with `GET /api/worker/shift`, start with `POST /api/worker/shift/start`, and end with `POST /api/worker/shift/end`. The database prevents concurrent active shifts for the same worker. Route, arrival, failure and collection transitions require an active shift. A shift cannot end while any assigned, on-the-way or arrived pickup remains open; complete, fail, or ask a manager to reassign those pickups first.
- Once a worker marks a pickup arrived, `POST /api/worker/tasks/{id}/collection-code` emails a six-digit, five-minute code to the pickup citizen. Requests are limited to one per pickup every 60 seconds; Redis atomically enforces five failed attempts. Only a pickup-bound HMAC digest is kept in Redis, and the code is deleted after successful completion when Redis is available; if Redis is unavailable after the database commit, the pickup's completed state prevents reuse and Redis TTL expires the digest. Email delivery must be enabled; delivery failure returns `503` and clears the pending code when Redis is available.
- Workers complete an arrived pickup using multipart `POST /api/worker/tasks/{id}/collection`: JSON part `details` contains `code`, positive `weightKg` (up to 999999.99, two decimal places) and `segregationStatus` (`CORRECT` or `MIXED`); repeated `before` and `after` image parts each require 1–5 JPEG, PNG or WebP images, up to 10 MiB apiece. The server verifies image signatures and does not trust filenames. A successful transaction stores weight, segregation, evidence metadata and the `COLLECTED` audit event, and releases reserved slot capacity. Evidence objects are private in S3-compatible storage; object keys are never returned to the browser. `GET /api/worker/collections?date=YYYY-MM-DD` lists only the signed-in worker's completed collections.
- `GET /api/public/municipalities` returns public municipality IDs/codes/names; `GET /api/public/municipalities/{id}/wards` returns wards belonging to that municipality, or a 404 for an unknown municipality.
- `GET /api/addresses` lists only the signed-in citizen's saved addresses. `POST /api/addresses` and `PUT /api/addresses/{id}` accept `{"label":"Home","address":"Example street","wardId":48}`; `DELETE /api/addresses/{id}` removes an owned address. The API derives the owner and municipality from the session and rejects wards outside that municipality. Create returns 201; delete returns 204. Other owners' IDs return 404.
- `GET /api/slots/availability?wardId={wardId}&date=YYYY-MM-DD` returns the three collection slots and their configured capacity/remaining counts. Capacity is unavailable until configured; setting capacity to zero disables a slot. Dates use `Asia/Kolkata` and must be today or later.
- Managers set capacity using `PUT /api/admin/slot-capacity` with `{"wardId":48,"date":"YYYY-MM-DD","slotId":"MORNING","capacity":18}`; `GET /api/admin/slot-capacity?wardId={wardId}&date=YYYY-MM-DD` views it. `SUPER_ADMIN` is global, `CITY_ADMIN` is limited to their municipality, and `WARD_OFFICER` is limited to their assigned ward. Capacity cannot be reduced below current reservations.
- Citizens create bookings with `POST /api/pickup-requests`, sending `Idempotency-Key` and `{"addressId":"...","category":"...","date":"YYYY-MM-DD","slotId":"MORNING","notes":"..."}`. The authenticated user, municipality, ward and address ownership are enforced server-side. `GET /api/pickup-requests` supports optional `status`, `page` (default 0) and `size` (default 20, max 100); `GET /api/pickup-requests/{id}` reads a single owned booking. `PATCH /api/pickup-requests/{id}/cancel` cancels and releases capacity; `PATCH /api/pickup-requests/{id}/reschedule` accepts `{"date":"YYYY-MM-DD","slotId":"AFTERNOON"}`. Pending/approved bookings can be cancelled or rescheduled repeatedly. Booking history is returned with each booking.
- Booking creation is idempotent per citizen/key, enforces one active booking per address/date, and reserves/releases capacity transactionally. V4 also stores status events. Holiday administration and same-day cutoff rules are not implemented; same-day dates are currently accepted.
- Citizens and staff must have `ACTIVE` status and verified email to log in. Exception: a verified worker with `PENDING_APPROVAL` status can sign in to inspect only their application workflow; worker operations remain unavailable until manager approval sets the account to `ACTIVE`. No demo user account or privileged account is seeded. The `dev` profile seeds two explicitly labelled demo municipalities (IDs 1 and 2) only.
- The first `SUPER_ADMIN` is provisioned manually after Flyway has created the schema. Build the jar, then run `java -jar target\cleancity-backend-0.0.1-SNAPSHOT.jar --generate-super-admin-hash` in an interactive terminal. Enter a unique password (at least 12 characters and no more than 72 UTF-8 bytes) at the hidden prompt; do not put it in a command argument or chat. Insert one `cc_users` row using the printed BCrypt hash, a UUID, `role='SUPER_ADMIN'`, `account_status='ACTIVE'`, `email_verified=TRUE`, and `NULL` municipality/ward IDs. Example, replacing every placeholder before execution:

  ```sql
  INSERT INTO cc_users
      (id, email, email_normalized, password_hash, display_name, role, account_status,
       email_verified, municipality_id, ward_id)
  VALUES
      (UUID(), 'admin@example.org', 'admin@example.org', '<BCrypt hash from CLI>',
       'Initial platform administrator', 'SUPER_ADMIN', 'ACTIVE', TRUE, NULL, NULL);
  ```

  This bootstrap command exits without starting Spring. If `System.console()` is unavailable, run it from Windows Terminal or another interactive terminal. Never seed this account in a migration or commit its hash.
- `GET /api/admin/admin-users?role=CITY_ADMIN|WARD_OFFICER&page=0&size=20` lists administrator accounts visible to the caller. `POST /api/admin/admin-users` accepts `{"name":"City Manager","email":"manager@example.org","role":"CITY_ADMIN","municipalityId":1}` or a ward-officer request including its `wardId`; it returns `202` and emails a one-time invitation. `POST /api/admin/admin-users/{userId}/resend-invitation` invalidates prior unused invitations before sending another. `SUPER_ADMIN` can invite city and ward administrators; a `CITY_ADMIN` can invite ward officers only in their municipality. No API can create another `SUPER_ADMIN`.
- The invite email links to `GET /api/auth/accept-admin-invitation?token=...`, a small password-setting page served by the API. It posts the token and a new password to `POST /api/auth/accept-admin-invitation`; the page obtains a session CSRF token first. Acceptance is one-time, expires after `ADMIN_INVITATION_TTL` (default `24h`), verifies the email, and activates the invited account. Passwords must be at least 12 characters and at most 72 UTF-8 bytes. Configure `PUBLIC_API_URL` to the externally reachable HTTPS API origin and configure email before inviting staff. Redact invitation and email-verification query strings from proxy/access logs.
- The `dev` profile seeds demo wards (Bhopal ward IDs 48/52 and Indore IDs 1048/1052) only. These are sample IDs/names, not official ward data; production directory results depend on municipality data loaded by an authorized deployment process.
- Local Compose enables SMTP against Mailpit. The inbox UI is `http://localhost:8025`; never expose Mailpit or demo municipality data in production. For real mail, supply an SMTP provider's host, port, username, password, sender address and TLS settings through secrets/environment variables.
- Local Compose uses Redis with a password and append-only persistence for short-lived collection-code state, plus LocalStack's S3-compatible API for local collection images. The backend uses the MinIO Java SDK against this S3 API. Production can use Supabase Storage's S3-compatible endpoint with a private bucket created in advance and `S3_CREATE_BUCKET=false`; configure `S3_REGION` and keep all S3 credentials server-side. Production must use a dedicated least-privilege storage identity, private buckets, HTTPS, encryption at rest, secret management, evidence retention/deletion policy and backups appropriate to the municipality. Do not expose Redis, object storage or Mailpit publicly.
- If mail is not configured, registration/resend returns `503` and does not create an account. Verification tokens are random, expire after 30 minutes and are stored as SHA-256 digests.
- The frontend origin is configured with `FRONTEND_ORIGIN`. Only configure explicit trusted origins; do not use wildcard CORS with credentials.
- Set `SESSION_COOKIE_SECURE=true` behind HTTPS in staging/production.
- The session cookie is HttpOnly. The CSRF token is returned in the bootstrap JSON response and is not stored in localStorage.
- Session JDBC schema auto-initialization is disabled by default; the `dev` profile enables it for local development. Production must keep it disabled and create/manage session tables through a reviewed release process.
- The frontend integration status and locally runnable configuration are documented in [the frontend README](../cleancity-frontend/README.md). Rewards, notifications, admin complaint resolution, auto-assignment, vehicles, leave, a production email outbox, evidence antivirus scanning/redaction, user-facing evidence retrieval and production object-storage lifecycle management remain unsupported. Capacity concurrency, booking lifecycle, Redis code limits and S3-compatible storage failure recovery still need live integration/load tests before production. Do not deploy this foundation with real user data.
