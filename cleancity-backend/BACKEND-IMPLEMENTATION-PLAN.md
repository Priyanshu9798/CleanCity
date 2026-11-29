# CleanCity Backend Implementation Plan

## 1. Purpose and decisions

Build a production-minded Java/Spring Boot backend for the existing React/Vite CleanCity frontend, using MySQL as the system of record. The launch target is the complete endpoint inventory in `cleancity-frontend/api-endpoints.txt`, across all listed roles. Delivery should be incremental and gated by tests; "all endpoints before launch" does not mean implementing them in one untestable batch.

Decisions supplied for this plan:

- Launch scope: all listed roles and endpoints before launch.
- Authentication: server-side session with a Secure, HttpOnly cookie.
- Hosting: consider free/low-cost options such as Vercel, Render and Zoho; no single provider selected.
- Database: MySQL, as requested.

Recommended technical baseline:

- Java 21 LTS and the latest supported Spring Boot release compatible with the selected host and dependency set. Pin exact patch versions when creating the project.
- Current implementation baseline: Java 21 is the Maven and Docker target. Keep Java 21 tests and container builds as a required release check.
- Spring MVC, Spring Security, Spring Data JPA, Jakarta Bean Validation and Flyway.
- MySQL 8 as the authoritative datastore. Use a local Docker MySQL instance for development and integration tests.
- Spring Session JDBC for durable HTTP sessions in MySQL initially. Add Redis only when a specific caching, throttling, job-queue or scale requirement justifies operating it.
- OpenAPI 3 as the API contract; publish the generated API documentation in non-production environments only.
- JUnit 5, Spring Boot Test, Spring Security Test and Testcontainers for MySQL-backed tests.
- A modular monolith, organized by business domain. Do not start with microservices.

## 2. Repository findings

### Current state

- `cleancity-backend/` is present but contains no implementation files.
- The frontend is a React 18/Vite app. Its configured API base URL defaults to `http://localhost:8080/api`.
- `src/api/backend.js` and `src/api/contracts.mjs` are partial HTTP facades, not a fully integrated data layer.
- `src/api/authApi.js`, `pickupApi.js` and `complaintApi.js` branch between HTTP and mock behavior. `VITE_MOCK` defaults to mock mode.
- `src/api/mock.js` persists the demo database in browser localStorage. `App.jsx` and role workspaces also read or mutate mock state directly. Changing `VITE_MOCK=false` alone will not connect the application end-to-end.
- `src/store/authStore.js` persists demo identity in localStorage. It must not be used to persist production credentials or session secrets.
- The endpoint list is broader than the implemented adapters: registration/recovery, many citizen actions, worker operations, admin CRUD and actions, operator, super-admin, media, WebSocket events and several list/detail flows remain to be integrated.
- The app has mock-only/demo limitations: authorization and tenant isolation are not real, email is not delivered, evidence is browser-local, GPS is simulated/private, and several workflows or screens are incomplete.

### Documentation reviewed

All Markdown documents present under `cleancity-frontend/` were reviewed:

- [README.md](../cleancity-frontend/README.md)
- [BACKEND-HANDOVER.md](../cleancity-frontend/docs/BACKEND-HANDOVER.md)
- [API-DTO-PROPOSALS.md](../cleancity-frontend/docs/API-DTO-PROPOSALS.md)
- [ENGINEERING.md](../cleancity-frontend/docs/ENGINEERING.md)
- [FINAL-VERIFICATION.md](../cleancity-frontend/docs/FINAL-VERIFICATION.md)
- [HANDOVER.md](../cleancity-frontend/docs/HANDOVER.md)
- [COMPONENT-REFERENCE.md](../cleancity-frontend/docs/COMPONENT-REFERENCE.md)
- [SCREEN-AUDIT.md](../cleancity-frontend/docs/SCREEN-AUDIT.md)
- [RELEASE-AUDIT.md](../cleancity-frontend/docs/RELEASE-AUDIT.md)
- [MAPS.md](../cleancity-frontend/docs/MAPS.md)

The handover documents are explicit that DTOs and endpoints are proposals, not implemented server contracts. They contain historical test/build results from different revisions; those results are not a current baseline. Re-run the frontend tests and build before integration. `SCREEN-AUDIT.md` is a static/historical screen inventory, not proof that all listed flows are implemented or browser-verified.

### Contract gaps to resolve before coding endpoints

1. Define canonical request/response DTOs, enum values, ID formats, validation errors and pagination from the proposal and actual form usage. Current forms often send display labels where production APIs should use stable IDs.
2. Resolve examples that disagree: `kg` vs `weightKg`, `mediaIds` vs `evidenceMediaIds`, categories/slots as labels vs IDs, and returned pickup fields/statuses.
3. Use one canonical route for each operation. Expand the abbreviated admin paths in `api-endpoints.txt` into full routes and verify every CRUD/action verb in OpenAPI.
4. Decide whether all documented endpoints are production-enabled at launch or whether some are explicitly disabled by policy. The agreed scope is full endpoint coverage; privileged actions such as impersonation must not be implemented as unrestricted convenience endpoints.
5. Confirm municipal policy values that are currently demo assumptions: slot capacities, cancellation/reschedule rules, SLA targets, reward points/expiry, approval requirements, retention periods and exact meaning of status transitions.

## 3. Target architecture

### Backend layers

```text
HTTP controllers
  -> application services (authorization + business use cases + transaction boundary)
    -> domain rules/state transitions
      -> repositories
        -> MySQL
```

Keep controllers thin. Controllers translate HTTP to typed DTOs; services enforce authorization, tenant scope, state transitions and atomic business rules. JPA entities are persistence models and must not be returned directly as API responses.

Suggested package layout:

```text
com.cleancity
  common/                 errors, pagination, clock, auditing, IDs
  security/               session configuration, CSRF, role/scope policies
  identity/               users, registration, verification, password recovery
  municipality/           municipalities, wards, scoped administration
  directory/              public categories, guides, centers, stats
  scheduling/             schedules, holidays, slots, capacity
  pickup/                 requests, state transitions, assignment, ratings
  worker/                 shifts, tasks, location, leave, performance
  complaint/              reports, duplicate checks, SLA, actions, comments
  media/                  upload policy, metadata, access control
  rewards/                immutable ledger, vouchers, redemption, review flags
  notification/           preferences, inbox, delivery jobs
  operations/              centers, reviews, materials, vehicles, announcements
  administration/         analytics, settings, audit, platform management
  realtime/                authenticated WebSocket/STOMP configuration
```

Use explicit modules and domain ownership while deploying one Spring Boot application and one MySQL database. Separate processes/services can be considered later based on actual traffic and operational needs.

### Cross-cutting API conventions

- Keep the existing `/api` prefix initially so it matches `VITE_API_URL` and existing adapters. All routes below are relative to that base URL. Define and document a versioning policy before public launch; if choosing `/api/v1`, change the frontend base URL and contract tests in the same change.
- Use JSON DTOs, ISO-8601 dates, UTC instants for timestamps, and `Asia/Kolkata` for municipal calendar/business dates. Persist instants in UTC; represent collection dates as SQL `DATE` and interpret them in the municipality timezone.
- Use stable IDs, not names or display labels, for municipality, ward, category, address, worker, vehicle and slot references.
- Standard list response: `{ "items": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 }`; enforce a maximum page size and stable sorting.
- Standard error response: `{ "code": "SLOT_FULL", "message": "Collection slot is full", "fieldErrors": {}, "traceId": "..." }`. Return 400 validation, 401 unauthenticated, 403 unauthorized, 404 unavailable/not found, 409 state or capacity conflict, and 429 rate limited. Do not expose stack traces or sensitive data.
- Generate and commit an OpenAPI definition; contract tests must ensure controllers and frontend adapters agree.

## 4. Data and tenant model

Every tenant-owned row must be scoped by `municipality_id`; ward-owned records also carry `ward_id`. The authenticated session determines the actor. Never trust a client-supplied owner, role, municipality, ward or reward balance. Enforce scope in service/repository queries and write paths, not just UI filters.

Core table groups to design and migrate with Flyway:

| Domain | Main records and constraints |
|---|---|
| Identity | `users`, `user_roles` or role assignments, `sessions`, `email_verification_tokens`, `password_reset_tokens`, registration/application status; unique normalized email and securely hashed passwords |
| Geography | `municipalities`, `wards`; unique ward code within municipality; no assumption that ward number alone is globally unique |
| Citizen | `addresses` owned by a user, validated municipality/ward and optional coordinates |
| Workforce | `workers`/profiles, `vehicles`, `worker_shifts`, `worker_locations`, `leave_requests`; active status and same-ward assignment rules |
| Scheduling | `ward_schedules`, `time_slots`, `holidays`, `slot_capacity` and reservations; unique capacity key by municipality/ward/date/slot |
| Pickups | `pickup_requests`, `pickup_status_events`, assignments, collection details, ratings; explicit legal state machine and ownership |
| Complaints | `complaints`, comments, upvotes, assignments, SLA events, ratings and reopen/reminder records |
| Media | `media_objects` with opaque object key, owner/tenant, MIME, byte size, checksum and lifecycle state; binary files should be in object storage, not MySQL |
| Rewards | append-only `reward_ledger`, `vouchers`, `redemptions`, `fraud_flags`; unique source reference prevents duplicate earning |
| Operations | centers, materials/logs, reviews, announcements, notification preferences and notifications |
| Governance | audit events, grouped settings, feature flags, admin provisioning and impersonation records |

Use foreign keys, useful compound indexes, unique constraints and database migrations. Tenant-scoped uniqueness should include municipality where appropriate. Store money/rates as fixed-precision decimals, not floating point. Define retention/deletion rules for personal data and audit records with the municipal/legal owner before launch.

### Concurrency and idempotency rules

- Booking/capacity: reserve a slot atomically in the same transaction as creating the pickup. Use a locked capacity row or a conditional atomic update, then return 409 if full. Test concurrent requests against MySQL; UI validation is not sufficient.
- Collection/rewards: state transition, collection facts, status history and exactly-once reward credit commit together. Add a unique ledger reference for the source pickup.
- Redemption: check balance, voucher stock and ledger append atomically. Never calculate an authoritative balance in the browser.
- Mutating operations exposed to retries (create booking, collect, redeem, upload-finalize) should support an idempotency key or a unique business reference.
- Every significant transition appends an immutable status/audit event in the same transaction as the business mutation.

## 5. Authentication, authorization and security

### Session design (selected)

- Use Spring Security with server-side sessions and Spring Session JDBC backed by MySQL. Issue an opaque session cookie; do not issue or persist JWT access/refresh tokens under this selected design.
- Cookie production flags: `Secure`, `HttpOnly`, `SameSite=Lax`, path `/`; use HTTPS only. Rotate the session identifier after login and privilege changes; invalidate it on logout, password reset, account disablement and expiry.
- Apply idle and absolute expiration, session concurrency policy and CSRF protection. Require a CSRF token/header for state-changing requests; `HttpOnly` does not prevent CSRF.
- When frontend and API are on separate subdomains, configure exact CORS origins, `allowCredentials`, and matching frontend credentials behavior. Prefer `app.<owned-domain>` plus `api.<owned-domain>` so the browser treats them as same-site. Free provider preview domains may not provide that relationship; validate cookie behavior before relying on them.
- Frontend must stop treating localStorage/Zustand identity as authentication authority. On app startup call `/users/me` (or a session endpoint) to discover the authenticated user; keep only non-secret presentation state in memory.

### Authorization model

- Server-side role and resource authorization for `CITIZEN`, `WORKER`, `WARD_OFFICER`, `CITY_ADMIN`, `CENTER_OPERATOR` and `SUPER_ADMIN`.
- Combine role checks with resource ownership and tenant/ward scope for every read and write. Return a consistent forbidden/not-found policy that does not leak another tenant's record existence.
- Define a permission matrix before implementation, then automate it. A route guard in React is only a UX feature.
- Worker actions additionally validate active employment, assigned task, active shift, assigned vehicle and allowed task transition.
- Center operators may act only on their approved center. Ward officers and city admins must be restricted to assigned geography. Super-admin-only cross-tenant actions must be separately audited.
- Impersonation, reading sensitive phone details, reward adjustments, approval and audit access require explicit permission, actor/reason capture and immutable audit events; consider step-up authentication for high-impact actions.

### Security controls

- Validate all input server-side (type, range, size, enum and cross-field business rules); normalize emails and protect against SQL injection using parameterized JPA/query APIs.
- Hash passwords with an appropriately configured modern adaptive encoder; never store recoverable passwords. Rate-limit login, registration, verification resend and reset requests; use generic recovery responses to reduce account enumeration.
- Email verification and reset tokens must be random, single-use, short-lived, hashed at rest and invalidated on use or password change. Send through a real email provider only after configuring secrets and sender-domain protection.
- Apply request-size limits, MIME/content validation and malware-scanning policy to uploaded media. Never trust filenames or client MIME. Store opaque object keys and authorize every upload/download; use short-lived signed URLs or an authenticated media proxy.
- Keep secrets out of source, frontend bundles, logs and exception responses. Use environment/secret manager configuration and distinct development/staging/production credentials.
- Add security headers, TLS, dependency/image scanning, audit logging with PII redaction, login throttling, request correlation IDs and documented incident/backup recovery procedures.
- Design for India DPDP compliance: data minimization, purpose/consent notices, deletion requests and retention controls. Have the responsible organization/legal adviser confirm applicable obligations; this plan is not legal advice.

## 6. Endpoint delivery map

Implement and document the complete route inventory in [api-endpoints.txt](../cleancity-frontend/api-endpoints.txt). The route names below retain that inventory's groups; confirm exact verbs, full path composition and DTO schemas in OpenAPI before controllers are written.

| Delivery domain | Required coverage |
|---|---|
| Authentication | `POST /auth/register`, `/register-worker`, `/register-operator`, `/login`, `/refresh`, `/logout`, `/resend-verification`, `/forgot-password`, `/reset-password`; `GET /auth/verify-email`. Under server-side sessions, define `/login` as session creation, `/refresh` as renewal/rotation of a valid session (not JWT refresh), and `/logout` as invalidation. |
| Public directory | Municipalities and wards; waste categories and searchable guide; center search/detail with material, location, radius and open-now filters; public statistics. |
| Citizen account | `/users/me`, change password, delete request; address CRUD; slot availability; pickup create/list/detail/cancel/reschedule/rating; media upload; complaint create, nearby search, upvote, mine/detail, reopen/remind/rating; calendar; rewards balance/history/leaderboard/vouchers/redeem; notifications/read/read-all; citizen dashboard; center reviews. |
| Worker | Task list; shift start/end; location updates; task on-the-way, arrived, collect, fail and reorder; assigned complaint list/start/resolve/escalate/comment; leave submit/list; emergency unavailable; performance. |
| Ward/city admin | Dashboard overview/attention; application approvals and info/reject/approve; request list/detail/assign/slot/cancel/urgent/fail/auto-assign; complaints list/detail/assign/severity/resolve/reject/merge/escalate/comment; worker CRUD/verify/deactivate/reset/absence/performance; leave approval; reassignment proposals/confirmation; vehicle CRUD/maintenance; schedules, capacity and time slots; assignments generate/move/publish; holiday CRUD/impact; center verification/rejection/suspension and review moderation; reward rules/tiers/vouchers/redemptions/fraud flags; citizen list/detail/status/points/audited phone access; analytics; ward-scoped maps; announcements/send; audit logs; settings; waste/complaint categories; wards and admin users. |
| Center operator | Read/update owned center, timings/materials; materials logs; reviews and reply/report. |
| Super admin | Municipality and administrator management; carefully controlled impersonation; global settings and feature flags; platform statistics and health. |
| Realtime | Authenticated `/ws` STOMP connection; request tracking topic and ward-scoped truck topic. Enforce tenant and record authorization on subscription, not only on the handshake. |

For every endpoint specify: authorized roles and scopes, DTO schema, validation, side effects, transaction boundary, idempotency behavior, pagination/filtering, error codes, audit requirements and tests. Do not enable a route just because it exists in the list if its security policy has not been specified and tested.

## 7. Build sequence and completion gates

Each phase includes backend work, frontend adapter work and automated verification. Data migrations and OpenAPI changes are reviewed together.

### Phase 0 - Baseline and contract freeze

- Run the current frontend unit tests and build; record actual results. Inventory all API calls and direct mock/localStorage reads in screens/workspaces.
- Produce a role/permission matrix and resolve DTO/status/ID/time-zone/route inconsistencies listed above.
- Create initial OpenAPI contract and examples; agree on error, pagination and session conventions.
- Decide on custom domains, staging/production topology, email provider, object storage provider and municipal policy owners.

**Gate:** Every endpoint in the inventory has a contract, roles/scope, request and response shape, error behavior and an accountable policy owner. No frontend or backend release relies on demo credentials.

### Phase 1 - Backend foundation and identity

- Scaffold Spring Boot modular monolith; configuration profiles, health/readiness endpoints, structured logs and trace IDs.
- Add MySQL, Flyway, Spring Data, validation, Spring Security, Spring Session JDBC and local Docker development setup.
- Implement municipality/ward bootstrap data, user enrollment, citizen login/logout/session discovery, verification, password recovery/change, account status and initial admin provisioning.
- Build shared exception mapping, audit-event foundation and permission checks.
- Add auth/tenant isolation integration tests using MySQL Testcontainers.

**Gate:** Session cookie, logout/expiry, CSRF, denied roles, reset/verification token reuse and cross-municipality data access tests pass.

### Phase 2 - Citizen booking vertical

- Implement public municipalities/wards/categories/guide/centers/stats; profile and address management.
- Implement schedules, holidays and availability; atomic slot reservation, pickup create/list/detail/cancel/reschedule and state history.
- Wire the matching UI screens through API adapters and query/cache state. Keep mock mode explicit for development, not as a silent production fallback.

**Gate:** Concurrent booking cannot overfill capacity; citizens cannot access another user's address/request; all expected frontend states and 400/401/403/404/409 responses are contract-tested.

### Phase 3 - Workforce and dispatch

- Implement worker/admin task views, approval/scheduling/assignment, vehicle/shift/leave rules, task transitions, collection and failure reasons.
- Add audit history, collection ratings, worker performance and assignment/route APIs.
- Verify exactly-once state transitions and collection behavior.

**Gate:** Cross-tenant/ward assignment is denied; inactive worker/vehicle or invalid shift is rejected; duplicate collection cannot duplicate rewards or history.

### Phase 4 - Complaints and evidence

- Implement complaint create/list/detail/nearby duplicate checks, assignment, severity, SLA/escalation, comments, reopen/remind/rating/upvote and admin resolution.
- Add real object storage adapter, upload-intent/finalize or multipart endpoint, authorization and evidence metadata. Store keys in MySQL, not file bytes.
- Add scheduled SLA/reminder jobs through a persistent job/outbox design; make jobs idempotent.

**Gate:** Upload abuse limits, private evidence access, duplicate and ownership restrictions, SLA transitions and retry safety are tested.

### Phase 5 - Rewards and centers/operators

- Implement append-only reward ledger, collection award, balance/history/leaderboard, voucher management/redemption and fraud review.
- Implement public center directory/detail, operator-owned center/timing/material updates, material logs, reviews/replies/reports and municipal approval/moderation.

**Gate:** Concurrent redemptions cannot overspend or exceed voucher stock; duplicate earn/reversal rules are auditable; operator cannot access another center.

### Phase 6 - Administration and platform governance

- Complete remaining CRUD/configuration endpoints for workers, wards/admin users, schedules, vehicles, holidays, assignments, announcements, settings, categories and municipality-level operations.
- Complete analytics aggregates, admin dashboards, scoped maps, audit queries, citizen status/points and audited sensitive-phone access.
- Implement super-admin provisioning, global flags/settings and tightly controlled/audited impersonation.

**Gate:** Permission matrix test suite covers every route; tenant isolation is verified across all domains; all listed actions have positive and negative tests.

### Phase 7 - Notifications, realtime and operational readiness

- Implement notification inbox/preferences/read operations and email delivery through a provider adapter.
- Implement authenticated WebSocket/STOMP tracking and truck updates. Validate authorization on topic subscription and rate-limit location updates.
- Add monitoring, alerting, backups/restore exercise, production runbooks, load/security checks and deployment pipelines.
- Run end-to-end browser acceptance for all roles against staging; remove production access to demo account flows/data.

**Launch gate:** All documented endpoints are accounted for in the OpenAPI contract; automated suite and role-based browser scenarios pass; no critical/high security findings remain; backups and recovery are demonstrated; privacy, operations and support ownership are approved.

## 8. Frontend integration work

Backend completion alone will not connect the existing UI. Refactor incrementally:

1. Preserve `axiosClient` as the single HTTP client. Configure `withCredentials`, exact API base URL and development proxy; surface the standard error shape.
2. Add `/users/me` session bootstrap and replace demo local login as the production path. Production logout calls the backend and clears client state.
3. Create typed-by-contract service modules for each domain (auth, identity, pickup, complaint, worker, admin, operator, rewards, media, notifications, realtime); keep HTTP concerns out of page components.
4. Replace direct `read()`/`write()` calls in `App.jsx` and `features/operations/Workspace.jsx` with service hooks/adapters. Add server pagination, loading/empty/error states, optimistic behavior only where rollback is correct, and cache invalidation after mutations.
5. Replace demo labels with IDs, including address, ward, waste category, time slot, center and worker selections.
6. Replace local IndexedDB evidence with upload flow; use returned media IDs. Do not send browser filenames as trusted server references.
7. Replace simulated GPS/map data with authorized updates and WebSocket subscriptions. Keep map tile provider configuration separate from the API.
8. Add an explicit development-only mock configuration and prevent demo auth/accounts from being included in production builds. Never fall back to mock data after an API error.

## 9. Testing and quality gates

- Unit tests: domain state machines, validators, permission/scope services, slot rules, reward-ledger behavior, idempotency and date/time-zone rules.
- Repository/service integration tests: Testcontainers MySQL, Flyway migrations, unique constraints, locking and transaction rollback.
- HTTP tests: MockMvc, validation and error schema, session/CSRF, login throttling and the complete role/scope matrix.
- Concurrency tests: simultaneous booking, redemption, collection retries and upload-finalize retries.
- Contract tests: OpenAPI validation plus frontend adapter method/path/body/query tests. Add a test ensuring every documented route has a controller/security policy or is explicitly marked disabled.
- Realtime tests: authenticated connection, unauthorized topic subscription, tenant boundaries and disconnect behavior.
- Security checks: dependency scanning, secret scanning, container scanning, upload abuse, enumeration/throttling, session fixation, CSRF, CORS and authorization regressions.
- Frontend acceptance: citizen, worker, ward officer, city admin, center operator and super admin workflows; denied cross-account/cross-tenant requests; refresh/back/offline/error handling; desktop/mobile and keyboard accessibility.
- Quality gate: formatter/linter, compile, unit/integration/contract tests, production build and dependency/security scan in CI. Keep migration tests and database backup/restore verification in release workflow.

## 10. Hosting options and free-tier realism

No hosting provider was selected. Keep the application portable with Docker, environment-based configuration, Flyway and a provider-neutral object-storage adapter.

| Option | Suitable role in the plan | Constraints to verify before selecting |
|---|---|---|
| Vercel | Host the built Vite frontend as a static site. | Preview and production domains, environment variables, API cookie/CORS behavior and any frontend/serverless limits. It is not the MySQL host for this design. |
| Render | Candidate for a containerized Spring Boot web service and possibly a paid production service. | Confirm current Java/Docker support, free-instance sleep/CPU/memory limits, persistent connection/WebSocket behavior, outbound DB networking, deployment health checks and whether a managed MySQL offering exists. Do not assume its free tier is always-on or production-safe. |
| Zoho | Candidate only after identifying the specific Zoho product (for example, whether a persistent Java container service fits). | Confirm Java/Spring Boot support, always-on behavior, MySQL connectivity/managed database availability, WebSockets, background jobs, object storage, networking and current free-tier quotas. Do not assume a Zoho product is compatible just because it is Zoho. |
| MySQL | Use Docker locally; choose a managed MySQL service for a real deployment. | Verify durable storage, automated backups/restore, TLS, private networking, connection limits, region, data residency and price. Vercel/Render/Zoho must not be assumed to provide a free, durable MySQL database. |

Use free tiers only for synthetic-data development or a non-critical demo unless current provider terms and operational controls prove otherwise. A real municipal launch handles personal data and needs durable database storage, backups, monitoring, reliable scheduled jobs and incident response; these requirements may require a paid plan. Avoid placing real citizen data on a free or sleeping service. Verify current provider documentation and quotas immediately before deployment; this plan intentionally does not promise that any free plan satisfies production requirements.

Recommended deployment stages:

1. Local: Docker Compose for API + MySQL; optional mail/object-storage emulators; Vite proxy to API.
2. Preview: Vercel preview frontend plus a protected staging API/database with synthetic data. Configure matching owned-domain subdomains before testing cookie-based sessions.
3. Pilot/production: always-on backend, managed MySQL with tested backups, object storage, email delivery, TLS/custom domain, monitoring and separate credentials. Select Render or Zoho only after a technical proof of session cookies, DB networking, WebSockets and background jobs.

## 11. Deliverables

- Spring Boot source with domain modules, profile configuration and local Docker development setup.
- Flyway schema/data migrations and documented seed data for non-production.
- OpenAPI specification covering the entire approved endpoint set and shared DTO/error conventions.
- Role/permission matrix, tenant-scope rules and data-retention decisions.
- Unit, MySQL integration, HTTP security, contract and end-to-end acceptance tests.
- Frontend service adapters and migration away from direct mock/localStorage reads.
- Object-storage, email and realtime integration adapters.
- CI pipeline, deployment configuration, secret/environment inventory, backup/restore procedure and operational runbooks.

## 12. Open items before implementation

The plan can proceed with the choices already given, but these owners/decisions are required at Phase 0:

- Which exact Zoho product, if any, should be evaluated, and is Vercel-for-frontend plus Render-for-backend acceptable as a prototype topology?
- Which managed MySQL and object-storage providers are acceptable for staging and production? Is a paid production service acceptable if free tiers cannot meet reliability/privacy requirements?
- What custom domain will be used so Secure HttpOnly session cookies work consistently across frontend and API?
- Which email provider and sender domain should deliver verification and password-reset links?
- Who confirms official municipality/ward data, slot capacity, holidays, cancellation/reschedule rules, complaint SLA, reward policy and record-retention periods?
- Should staff be invited by administrators, or should the documented worker/operator self-registration routes remain open with approval gates?
- What launch region and privacy/data-residency requirements apply?

## 13. Source references

- Endpoint inventory: [api-endpoints.txt](../cleancity-frontend/api-endpoints.txt)
- DTO/error proposals: [API-DTO-PROPOSALS.md](../cleancity-frontend/docs/API-DTO-PROPOSALS.md)
- Implementation order and known frontend gaps: [BACKEND-HANDOVER.md](../cleancity-frontend/docs/BACKEND-HANDOVER.md)
- Frontend data-flow and migration notes: [ENGINEERING.md](../cleancity-frontend/docs/ENGINEERING.md)
- Current actual source roles and modules: [COMPONENT-REFERENCE.md](../cleancity-frontend/docs/COMPONENT-REFERENCE.md)
- Acceptance scenarios and integration assumptions: [FINAL-VERIFICATION.md](../cleancity-frontend/docs/FINAL-VERIFICATION.md)
- Current handover caveats: [HANDOVER.md](../cleancity-frontend/docs/HANDOVER.md)
- Map/GPS requirements: [MAPS.md](../cleancity-frontend/docs/MAPS.md)
- Release gaps: [RELEASE-AUDIT.md](../cleancity-frontend/docs/RELEASE-AUDIT.md)
- Historical screen inventory: [SCREEN-AUDIT.md](../cleancity-frontend/docs/SCREEN-AUDIT.md)
