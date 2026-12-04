# CleanCity Backend Developer Log

This is the chronological implementation record for future contributors. Update it in the same change as backend implementation work. Record the reasoning, file creation/edit order, exact contract and test evidence; do not describe intended work as completed.

## Project baseline and decisions

- The backend lives in `cleancity-backend/`; the React frontend is in the sibling `cleancity-frontend/` directory.
- The frontend handover and all Markdown documentation were analyzed before coding. The complete planned route list is `cleancity-frontend/api-endpoints.txt`; its DTO examples are proposals, not existing server contracts.
- The agreed direction is a Java/Spring Boot backend, MySQL, all listed roles/endpoints before launch, and server-side sessions using a Secure, HttpOnly cookie. Hosting is not selected.
- The host JDK is Java 17; the Maven and Docker target is Java 21. Java 21 verification runs inside the container build.
- Architecture is a modular monolith, not microservices. Browser localStorage is not an authentication, authorization, tenant-isolation or database boundary.

## Chronological implementation

### 0. Existing plan reviewed

Before backend source existed, `BACKEND-IMPLEMENTATION-PLAN.md` was created after reviewing the frontend handover, endpoint inventory, API facade, components and docs. It defines the architecture, data domains, role/security rules, endpoint coverage, integration work and delivery gates.

### 1. Maven project descriptor (`pom.xml`)

**Why first:** Dependencies and the Java/Spring compatibility baseline determine how later source files are structured and compiled.

**Created from:** Spring Initializr Maven project using Java 17 and Spring Boot web MVC, JPA, Security, validation, MySQL, Flyway, Actuator and JDBC sessions.

**Important correction:** Initializr first returned `4.2.0.RELEASE`, which Maven Central did not contain. Verified released Maven coordinates and pinned Spring Boot `4.0.10`. `java.version` is `17`. Test dependencies are Boot's split test starters. MySQL connector is runtime-scoped; Flyway's MySQL module is explicit.

**Current rule:** Edit `pom.xml` before adding code that needs a new external library, and document why the dependency is needed. Prefer framework-provided features over adding another package.

### 2. Application settings (`src/main/resources/application.properties`)

Configured port, session cookie name/flags/timeout, MySQL environment variables, JPA schema validation, UTC JDBC time zone, Flyway, JDBC-backed sessions, limited Actuator exposure and a single configurable frontend origin.

`DB_PASSWORD` is required from the process environment; credentials are not committed. `SESSION_COOKIE_SECURE` is false only for local HTTP development and must be true behind HTTPS. Session-table auto-initialization currently supports local setup; production migration ownership must be reviewed before launch.

### 3. Runtime entry point and initial API/security files

Spring Initializr created `src/main/java/com/cleancity/CleanCityBackendApplication.java`.

Then added in this order:

1. `src/main/java/com/cleancity/common/api/HealthController.java`: `/api/health`.
2. `src/main/java/com/cleancity/security/CsrfController.java`: public CSRF token bootstrap endpoint.
3. `src/main/java/com/cleancity/security/SecurityConfiguration.java`: explicit credentialed CORS, session-backed CSRF, HTTP Basic/form-login disabled, session fixation policy and 401 entry point.

The auto-generated in-memory password configuration was excluded; production must not start with a generated demo administrator.

### 4. Local database and container files

Added `.env.example` (placeholders only), `.gitignore` exclusions for `.env`, `.dockerignore`, `Dockerfile` (Java 17 build/runtime), and `docker-compose.yml` (MySQL 8.4 with a persistent named volume and health check).

No `.env` file or real password is checked in. Docker Compose syntax parsed successfully. The Docker daemon was not running during the initial validation, so an actual MySQL container/startup was not verified.

### 5. Initial tests and contributor run guide

Added `src/test/java/com/cleancity/CleanCityBackendApplicationTests.java` for the public health endpoint, CSRF endpoint and unauthorized access to a protected route. Added `README.md` with local run/build guidance and current scope limitations. Spring Initializr also supplied Maven wrapper files and `.mvn/wrapper/maven-wrapper.properties`.

`mvn clean package` was verified on Java 17 with all 3 tests passing. The generated Maven wrapper also ran tests successfully. `docker compose config --quiet` passed. A live database connection remains unverified because Docker Desktop's engine was unavailable.

### 6. Identity/session API slice (current change)

**Goal:** Persist account identity and implement real session login, logout and current-user lookup without pretending email verification or registration delivery exists.

**Implementation order and file responsibilities:**

1. `src/main/resources/db/migration/V1__identity_schema.sql` — create municipalities/wards foundations and tenant-aware `cc_users` table, unique normalized email, role/status constraints and lookup indexes.
2. `src/main/java/com/cleancity/identity/model/Role.java` and `AccountStatus.java` — enumerated role/account lifecycle vocabulary.
3. `src/main/java/com/cleancity/identity/model/UserAccount.java` — JPA mapping to the versioned schema; never serialize it directly to the browser.
4. `src/main/java/com/cleancity/identity/repository/UserAccountRepository.java` — normalized email lookup.
5. `src/main/java/com/cleancity/identity/security/CleanCityUserDetails.java` and `CleanCityUserDetailsService.java` — map persisted account to Spring Security; inactive, unverified and suspended accounts are not enabled for login.
6. `src/main/java/com/cleancity/security/SecurityConfiguration.java` — supply password encoder/authentication manager/session strategy/security-context persistence and make only login/health/CSRF public.
7. `src/main/java/com/cleancity/identity/api/LoginRequest.java`, `SessionUserResponse.java` and `AuthController.java` — validated JSON login, session establishment, logout and direct session-user response matching the frontend's existing `login()` shape.
8. `src/main/java/com/cleancity/identity/api/CurrentUserController.java` — authenticated `/api/users/me`.
9. `src/main/java/com/cleancity/common/api/ApiError.java` and `ApiExceptionHandler.java` — stable validation/authentication error shape.
10. Tests — cover email normalization, account-enabled rules, validation, invalid login, session/login/logout behavior, current-user access and CSRF (`CleanCityBackendApplicationTests.java`, `identity/security/CleanCityUserDetailsServiceTests.java`).
11. `README.md` — replace the initial auth-not-implemented note with the exact implemented routes and account provisioning limitations.

**Explicitly not claimed as done:** public registration, email verification delivery, password reset/change, role/tenant provisioning UI and admin management. The schema has lifecycle states, but only a verified ACTIVE account can authenticate. No demo user or bypass credential is seeded.

**Security/contract refinement:** The first test run found the CSRF filter's session repository/header behavior differed from the earlier cookie-token assumption. The backend now stores CSRF tokens in the same server-side session and reports the header name (`X-CSRF-TOKEN`) from the bootstrap endpoint. The frontend must send that header with the session cookie; this avoids storing CSRF or session secrets in localStorage. Login errors are generic for invalid/disabled/locked accounts, while infrastructure authentication failures are not converted into a misleading bad-password response.

**Verification evidence:** On 2026-11-29, `mvn -B clean package` passed on Java 17 with 10 tests passing (8 MVC/security tests and 2 user-details service tests). `docker compose config --quiet` passed with a temporary local `.env.example` copy, which was removed after validation. Docker/MySQL migration execution remains unverified because Docker Desktop's engine was not running.

**Current endpoint contract:** `GET /api/auth/csrf` returns `{headerName, token}`; send the token as `X-CSRF-TOKEN` with the same session cookie on unsafe requests. `POST /api/auth/login` takes `{email,password}` and returns the session user fields directly. `POST /api/auth/logout` returns 204. `GET /api/users/me` returns the same session user shape. Account registration/provisioning and verification remain intentionally unimplemented; no account can authenticate until it is provisioned as verified and ACTIVE in MySQL.

**At the end of the identity/session batch, the next task was public citizen registration; see the completed implementation in section 7.**

### 7. Citizen registration and email verification (2026-11-29)

**Goal:** Implement only public citizen self-registration and verify-email flow. The request never accepts a role, status, owner, or ward, so a client cannot create a worker/operator/admin account through this route. Staff applications and privileged provisioning remain separate work.

**File order and reason (dependencies/schema first, then model/services, controllers, tests and docs):**

1. `pom.xml` — add Spring Boot mail support so the SMTP integration uses the platform mail abstraction.
2. `src/main/resources/application.properties`, `application-dev.properties`, `.env.example` — add SMTP settings, sender address, public API URL and TTL; default profile does not seed demo cities. Local `dev` profile adds the development-only Flyway location.
3. `src/main/resources/db/migration/V2__email_verification_tokens.sql` — persist SHA-256 token digests, expiry and consumed state; associate tokens with accounts.
4. `src/main/resources/db/dev/R__demo_municipalities.sql` — seed explicit `Bhopal (Demo)` and `Indore (Demo)` rows only when the local `dev` profile is enabled, matching frontend demo municipality IDs.
5. `identity/model/Municipality.java`, `identity/repository/MunicipalityRepository.java` — validate submitted municipality existence.
6. `identity/model/EmailVerificationToken.java`, `identity/repository/EmailVerificationTokenRepository.java` — persist one-time tokens and pessimistically lock token rows during confirmation; invalidate older unused links when resending.
7. `identity/EmailAddress.java` — share email normalization between login, registration and resend.
8. `identity/api/VerificationTokens.java` — generate 256-bit URL-safe random tokens and SHA-256 digests; only raw tokens are put into outgoing verification mail.
9. `identity/email/VerificationEmailSender.java`, `SmtpVerificationEmailSender.java`, `EmailDeliveryConfiguration.java`, `EmailDeliveryException.java` — provider-neutral mail boundary, conditional SMTP integration and explicit disabled/failure behavior.
10. `docker-compose.yml` and `.env.example` — add local Mailpit SMTP and inbox UI; configure Compose to use the `dev` profile. Mailpit is local-only.
11. `identity/api/RegisterCitizenRequest.java`, `RegistrationAcceptedResponse.java`, `RegistrationService.java`, `RegistrationController.java` — validated citizen-only registration, generic anti-enumeration response, password hashing and token/email creation.
12. `identity/api/EmailVerificationService.java`, `ResendVerificationRequest.java`, `EmailVerificationController.java` — atomically verify or resend; verification is single-use, time-limited and does not sign in automatically.
13. `identity/api/InvalidRegistrationException.java`, `InvalidVerificationTokenException.java`, `common/api/ApiExceptionHandler.java`, `security/SecurityConfiguration.java` — map validation/provider/token errors and explicitly allow only the public identity routes.
14. `CleanCityBackendApplicationTests.java`, `identity/api/RegistrationServiceTests.java`, `EmailVerificationServiceTests.java` — exercise HTTP, privacy, validation, password/hash handling, duplicate behavior, municipality existence, resend, expiry and replay.
15. `README.md` and this log — document local mail workflow, profile, route contract, current limitations and command evidence.

**Contract:** `POST /api/auth/register` accepts `{name,email,password,municipalityId}`. Role/status are never accepted from the client; this route creates CITIZEN accounts only. It returns 202 and the same generic accepted message for new or duplicate eligible addresses. `GET /api/auth/verify-email?token=...` consumes a single-use token and activates that citizen. `POST /api/auth/resend-verification` accepts `{email}` and returns the same generic message for unknown, verified and pending addresses. Verification does not log the user in automatically. Tokens are 256-bit random URL-safe strings, stored only as SHA-256 digests, and expire after 30 minutes.

**Operational/security choices:** Local Compose enables SMTP against Mailpit and the `dev` profile seeds two demo municipality rows. Production must not activate `dev` or expose Mailpit. In other profiles SMTP is opt-in via `EMAIL_ENABLED=true`; without it registration/resend fails explicitly with 503 before committing an account. SMTP delivery is synchronous in the registration transaction for this initial slice; if sending fails, the transaction rolls back. A durable encrypted transactional outbox is a future improvement before high-volume production. Configure proxy/access logs to redact verification query strings.

**Verification evidence:** On 2026-11-29, `mvn -B clean package` passed on Java 17 with 25 tests (13 MVC/security, 4 email-verification, 6 registration and 2 user-details tests). `docker compose config --quiet` passed using a temporary copy of `.env.example`; that temporary `.env` was removed. Compose/MySQL was not started because Docker Desktop is unavailable, so actual Flyway execution and SMTP delivery remain unverified.

**Current next step:** public municipality/ward directory and citizen address persistence/validation, then the booking-capacity transaction. Existing demo municipality IDs are not official municipal configuration.

### 8. Public municipality/ward directory and citizen addresses (2026-11-29)

**Goal:** Add the next Phase 2 API slice using the frontend's proposed address contract, enforce citizen ownership and municipality/ward consistency on the server, and keep sample geography clearly separate from official municipal data.

**File order and responsibilities:**

1. `src/main/resources/db/migration/V3__citizen_addresses.sql` — add a composite user/municipality key and an `addresses` table with foreign keys that bind each address to its owner municipality and a ward in that same municipality.
2. `src/main/resources/db/dev/R__demo_wards.sql` — add Ward 48 and 52 sample rows under each dev municipality, using distinct stable ward IDs; names and rows are explicitly demo-only.
3. `municipality/model/Ward.java` and `municipality/repository/WardRepository.java` — map wards and provide municipality-scoped queries.
4. `municipality/api/MunicipalityResponse.java`, `WardResponse.java`, `MunicipalityNotFoundException.java`, `PublicMunicipalityService.java`, and `PublicMunicipalityController.java`; extend `identity/repository/MunicipalityRepository.java` — expose stable, sorted public municipality and ward directory responses, return 404 for an unknown municipality.
5. `address/model/Address.java` and `address/repository/AddressRepository.java` — persist address ownership/geography and query only by authenticated user ID.
6. `address/api/AddressRequest.java`, `AddressResponse.java`, `InvalidAddressRequestException.java`, `AddressNotFoundException.java`, `AddressService.java`, and `AddressController.java` — implement list/create/update/delete, trimming and bounds validation, ward/municipality validation, and non-disclosing 404s for IDs not owned by the caller.
7. `security/SecurityConfiguration.java` — allow public GETs for the directory and require `CITIZEN` role for all address routes; CSRF remains enabled for writes.
8. `common/api/ApiExceptionHandler.java` — return stable validation, address-not-found and municipality-not-found error shapes.
9. `CleanCityBackendApplicationTests.java`, `address/api/AddressServiceTests.java`, and `municipality/api/PublicMunicipalityServiceTests.java` — cover endpoint accessibility, citizen/CSRF gates, request validation, ownership-derived persistence and cross-municipality ward rejection.
10. `README.md` and this log — record routes, demo-data caveat, current frontend integration status and test/migration evidence.

**Contract:** `GET /api/public/municipalities` returns an array of `{id,code,name}`. `GET /api/public/municipalities/{id}/wards` returns an array of `{id,municipalityId,code,name}` and a 404 for unknown municipalities. Authenticated citizens use `GET /api/addresses`, `POST /api/addresses`, `PUT /api/addresses/{id}` and `DELETE /api/addresses/{id}`. Create/update accept `{label,address,wardId}`. The server derives owner and municipality from the authenticated session; the requested ward must belong to that municipality. Address reads and mutations are owner-scoped; another user's address ID is indistinguishable from a missing ID (404).

**Security/data choices and non-goals:** Database composite foreign keys enforce that both the owning account and ward match the address municipality, in addition to service-level ward validation. Address routes are citizen-only and unsafe requests remain CSRF-protected. Public geography is deliberately not invented: only the development profile gets the labelled demo municipality and ward fixtures. Production must load verified official geography. The frontend remains mock-backed and was not integrated in this backend-only batch. Booking, availability and capacity locking were the next domain slice at the time and are implemented in section 10.

**Verification evidence:** On 2026-11-29, `mvn -B clean package` passed on Java 17: 35 tests, 0 failures/errors (17 MVC/security, 3 address service, 3 municipality service and the existing 12 identity/security service tests). `docker compose config --quiet` passed using a temporary copy of `.env.example`, which was removed afterward. At this point Docker Desktop was unavailable; live MySQL/Flyway verification was completed later and is recorded in section 9.

**Next step at the end of this batch:** implement booking schedules and slot availability, followed by transactionally safe capacity reservation and pickup lifecycle (completed in section 10). Before production, replace demo geography with authoritative municipal data and run the migrations/integration tests against MySQL.

### 9. Local Docker database verification and frontend mock-mode decision (2026-11-29)

- User confirmed Docker is installed and asked to retain the frontend mock data for local management/testing. No frontend API-mode or mock-data files were changed.
- Docker Engine is available. Initial Compose startup found host ports 3306 (PID 6596) and 8080 (PID 5704) occupied by unrelated local processes; both were left untouched.
- Added configurable `MYSQL_HOST_PORT` and `BACKEND_HOST_PORT` (defaults 3306 and 8080), bound Compose ports to loopback only, and documented alternate ports. This machine's ignored `.env` uses MySQL port 3307, API port 8081 and the matching `PUBLIC_API_URL`.
- `docker compose up --build -d` succeeded. MySQL 8.4 and the backend/Mailpit services are running. Flyway history reports V1 identity schema, V2 verification tokens, V3 citizen addresses, and both dev repeatable seeds successful. Hibernate schema validation passed as part of application startup.
- Live HTTP checks passed at `http://localhost:8081`: health returned `UP`; public municipalities returned the two demo rows; Indore ward lookup returned the demo ward IDs 1048 and 1052. The database and app ports are bound to loopback. No frontend files or mock data were changed.
- The initial MySQL 8.4 seed run warned that `VALUES()` in `ON DUPLICATE KEY UPDATE` is deprecated. Updated both dev seed scripts to use row aliases and confirmed Flyway reran both repeatable migrations successfully without that deprecation warning. Flyway also warns that its latest verified MySQL version is 8.1; MySQL 8.4 migration succeeded, but review Flyway's supported-version matrix before production.
- The local Compose stack remains running for continued manual backend testing. The local `.env` was created from `.env.example` with placeholder passwords; replace them with machine-local values before sharing the environment. Frontend mock mode remains unchanged.

### 10. Manager-configured capacity and citizen pickup bookings (2026-11-29)

**Goal:** Add scheduling availability and a persisted pickup-request lifecycle while keeping all frontend mock data in place. Managers, not worker counts, define each ward/date/slot capacity.

**File/order responsibilities:**

1. `src/main/resources/db/migration/V4__scheduling_and_pickup_requests.sql` — add per-ward/date/slot capacity, pickup requests, per-user idempotency, active address/date uniqueness, tenant/address/capacity foreign keys, and immutable pickup status-event records.
2. `scheduling/model/PickupSlot.java`, `SlotCapacity.java`, `SlotCapacityId.java`; `scheduling/repository/SlotCapacityRepository.java` — define the three supported slots and the composite-key capacity mapping, including lock/conditional reservation operations.
3. `scheduling/api/SlotCapacityRequest.java`, response records, `SlotCapacityService.java`, `SlotCapacityController.java` — manager capacity set/read and citizen availability, with manager-role scope checks.
4. `pickup/model/PickupStatus.java`, `PickupRequest.java`, `PickupStatusEvent.java`; `pickup/repository/PickupRequestRepository.java`, `PickupStatusEventRepository.java` — persist booking state, capacity keys and status history.
5. `pickup/api` request/response records and `PickupService.java`, `PickupController.java` — create/list/read/cancel/reschedule bookings, require idempotency key on create, derive tenant/address identity from the authenticated user, and atomically reserve or release capacity.
6. `common/api` domain exceptions and `ApiExceptionHandler.java`; `security/SecurityConfiguration.java` — expose only citizen scheduling/booking operations to citizens and capacity management to scoped manager roles, with CSRF on unsafe requests.
7. Scheduling, pickup and application tests — cover role/ward scope, unavailable unconfigured slots, reserved-capacity constraints, booking state operations and endpoint permission boundaries.
8. `README.md` and this log — record request shapes, access rules, local database evidence, current non-goals and remaining verification.

**Confirmed policy and contract:** Capacity is explicitly configured per ward, collection date and slot. Slots are `MORNING`, `AFTERNOON`, `EVENING`; unconfigured slots are unavailable and zero capacity disables a slot. `SUPER_ADMIN` can configure globally, `CITY_ADMIN` only in their municipality, and `WARD_OFFICER` only for their assigned ward. Dates use `Asia/Kolkata` and today or later is accepted. `POST /api/pickup-requests` requires `Idempotency-Key`; the server derives owner and tenant from the session and validates that the address belongs to the citizen and requested ward. Citizens can list/read only their own requests, cancel or reschedule while status is `PENDING` or `APPROVED`, and may reschedule repeatedly. Capacity is held transactionally and released on cancel/reschedule. No initial capacity values are seeded.

**Security/data choices and deliberate non-goals:** A DB uniqueness guard prevents multiple active bookings for a citizen/address/date, and foreign keys constrain the booking to the same owner, municipality, ward and configured slot. A status-event row records booking creation, cancellation and rescheduling. Availability and booking routes are citizen-only; managers cannot read citizen bookings through this slice. Holiday administration, worker assignment/status workflows, and same-day time cutoffs are not included. The frontend stays in mock mode.

**Verification evidence:** The first `mvn -B test` run exposed (1) a duplicate `Address.getWardId()` and a wrong Spring import; after those compile fixes, it exposed nested Mockito stubbing in three scheduling test setups. The tests now create ward mocks before starting repository stubs. `mvn -B test` passed with 46 tests and no failures/errors; `mvn -B clean package` also passed on Java 17. `docker compose up --build -d backend` rebuilt and restarted the service using the existing local MySQL volume. Backend startup logs confirmed Flyway validated its migrations, successfully applied V4 to MySQL 8.4, and initialized the JPA entity manager with schema validation enabled. A direct `mysql -e` verification attempt initially failed because PowerShell/shell quoting dropped the query; rerunning the query through a base64-decoded SQL pipe returned successful V1–V4 and development repeatable seed entries. Live checks at `http://localhost:8081` returned health `UP`, two demo municipalities, and HTTP 401 for anonymous slot availability. `docker compose config --quiet` passed. Flyway continues to warn that its latest verified MySQL version is 8.1 although the migration succeeded on 8.4.

**Remaining before production:** Add MySQL-backed integration/concurrency tests for simultaneous capacity reservation and full cancellation/reschedule workflows; provision a real manager and citizen through a secure admin workflow; implement holiday and same-day cutoff policy if required; wire the frontend only after its mock/API mode is deliberately switched; and complete remaining role workflows and production controls.

### 11. Self-service profile and password change (2026-11-29)

**Goal:** Complete the next citizen-account slice from Phase 2 with authenticated profile read/update and a secure password-change flow. Frontend mock behavior remains untouched.

**File/order responsibilities:**

1. `src/main/resources/db/migration/V5__user_profile_and_password_change.sql` — add an optional 10-digit phone field to `cc_users` with a database check constraint.
2. `identity/model/UserAccount.java`, `identity/security/CleanCityUserDetails.java`, `identity/api/SessionUserResponse.java` — map phone data and expose it additively in the session/profile response while retaining existing constructor compatibility.
3. `identity/repository/UserAccountRepository.java` — add a pessimistic account-row lookup so profile/password updates serialize against concurrent changes.
4. `identity/api/UpdateProfileRequest.java`, `ChangePasswordRequest.java`, `UserProfileService.java`, `CurrentUserController.java` — implement `GET/PUT /api/users/me` and `POST /api/users/me/change-password`.
5. `UserProfileServiceTests.java` and `CleanCityBackendApplicationTests.java` — cover trimming/clearing optional phone, current-password verification, BCrypt byte limit, session rotation/revocation, CSRF, validation and response shape.
6. `README.md` and this log — record fields, immutable account properties, password/session behavior and verification.

**Contract and security decisions:** Profile update accepts name and an optional ten-digit phone; blank/null clears phone. Email changes remain unavailable until an email-change verification flow exists. Role, municipality and ward are never writable through self-service. Phone is not verified and must not be used for authentication or recovery. Password changes require the current password, enforce the BCrypt 72-byte input limit, reject reusing the current password, rotate the current server session ID, and revoke other indexed sessions for that account. The update locks the account row and changes only the password hash. Account deletion requests are not included because retention/DPDP policy still needs an accountable owner.

**Verification evidence:** The initial targeted run exposed a missing import and an unnecessary test stub; both were corrected. `mvn -B clean package` passed on Java 17 with 53 tests; after adding focused profile-read and password-reuse cases, final `mvn -B package` passed with 55 tests and no failures/errors. `docker compose up --build -d backend` applied V5 successfully to local MySQL 8.4; Flyway history showed V1–V5 and development seed migrations successful, and Hibernate initialized with schema validation enabled. `docker compose config --quiet` passed. Live HTTP checks returned health `UP` and 401 for anonymous `GET /api/users/me`. The profile/password service and HTTP behavior are covered by unit/MVC tests; an authenticated manual end-to-end change against MySQL was not run.

**Next step:** Begin the workforce/dispatch phase after deciding staff enrollment policy (administrator invitation versus public worker/operator applications with approval). Then implement the selected onboarding path and scoped worker/admin task assignment before collection-state transitions.

### 12. Public worker applications and manager approval (2026-11-29)

**Goal:** Implement the selected public worker-application flow before connecting the frontend to these routes. Applicants must verify email, then receive approval from an authorized manager before accessing worker operations. Frontend mock behavior remains untouched.

**File/order responsibilities:**

1. `src/main/resources/db/migration/V6__worker_applications.sql` — add worker application state and append-only lifecycle events, with user/municipality/ward/reviewer foreign keys, queue indexes and status/event constraints.
2. `worker/model/WorkerApplicationStatus.java`, `WorkerApplication.java`, `WorkerApplicationEvent.java` — represent the application lifecycle and audit records.
3. `worker/repository/WorkerApplicationRepository.java`, `WorkerApplicationEventRepository.java` — add applicant and locking lookups plus paged, municipality/ward-scoped review queries; hide applications that have not completed email verification.
4. `identity/api/RegisterWorkerRequest.java`, `worker/api/SubmitWorkerApplicationRequest.java`, `ReviewWorkerApplicationRequest.java`, `WorkerApplicationResponse.java`, `WorkerApplicationPageResponse.java` — define validated request/response contracts.
5. `identity/api/RegistrationService.java` and `RegistrationController.java` — share the existing generic registration/email verification behavior while validating worker ward ownership and creating the application/event in the same transaction.
6. `identity/api/EmailVerificationService.java`, `identity/model/UserAccount.java`, `identity/security/CleanCityUserDetails.java` — transition a verified worker to pending approval, preserve citizen activation, and allow pending/rejected applicants to authenticate only for application status.
7. `worker/api/WorkerApplicationService.java`, `WorkerApplicationController.java`, `AdminApprovalsController.java`, and `security/SecurityConfiguration.java` — implement applicant status/resubmission and manager-scoped queue/decisions. General worker operations require an active, verified worker; pending approval cannot access them.
8. `identity/api/RegistrationServiceTests.java`, `EmailVerificationServiceTests.java`, `worker/api/WorkerApplicationServiceTests.java`, `CleanCityBackendApplicationTests.java` — exercise registration ownership validation, verification state, approval activation, reason requirements, tenant isolation, route authorization and pending-worker restrictions.
9. `README.md` and this log — record the API contract, lifecycle/security decisions, and actual validation evidence.

**Contract and security decisions:** `POST /api/auth/register-worker` accepts `name`, `email`, `password`, `municipalityId`, `wardId` and `reference`; the selected ward must belong to the municipality. Email verification moves the worker from `PENDING_VERIFICATION` to `PENDING` and the account to `PENDING_APPROVAL`. Applicants can read their own `GET /api/worker/application`; `PUT` resubmission is permitted only from `NEEDS_INFO`. Rejection and information requests require a reason. Approval activates the account. `SUPER_ADMIN` sees all applications; `CITY_ADMIN` is municipality-scoped; `WARD_OFFICER` is ward-scoped. The review queue excludes unverified applicants. State transitions create audit events. There is no public account-role selection, worker task API, operator role, manager provisioning flow or frontend integration in this slice.

**Verification evidence:** On 2026-11-29, `$env:JAVA_HOME='C:\\Program Files\\Java\\jdk-17.0.18'; mvn -B clean package` passed with 65 tests and no failures/errors. Local Docker Compose was available during the first V6 rollout: Flyway applied V6 to the existing MySQL 8.4 database, Hibernate initialized with schema validation, `/api/health` returned `UP`, and anonymous worker-application/admin-approval requests returned 401. A later tightening change added the explicit active-worker guard for non-application worker routes; its Java 17 clean build and tests passed. The attempted final Compose rebuild was interrupted, and a subsequent status check found the Docker Desktop Linux engine unavailable. Therefore the database migration is confirmed applied, but the currently running container was not confirmed to include that final guard change. Rebuild and recheck the container when Docker is available.

**Next step:** Start the initial manager pickup dispatch slice; see section 13. Manager provisioning and full worker workflows remain outstanding.

### 13. Pickup review, assignment and initial worker task transitions (2026-11-29)

**Goal:** Build the first working dispatch vertical using approved workers and the existing pickup lifecycle. This is backend-first; no frontend mock or API adapter changes were made.

**File/order responsibilities:**

1. `src/main/resources/db/migration/V7__pickup_dispatch.sql` — add a nullable assigned-worker reference constrained to the same municipality and ward; extend pickup event records with worker-change references and failure reason; allow the new event types.
2. `identity/repository/UserAccountRepository.java`, `pickup/repository/PickupRequestRepository.java` — add locking lookups for eligible workers and in-scope dispatch mutations, plus paged manager/worker projection queries.
3. `pickup/model/PickupRequest.java`, `PickupStatusEvent.java` — represent assignment and explicit approval/scheduling/worker transitions; preserve transition actor, worker changes and failure reason in event records.
4. `pickup/api/PickupDispatchProjection.java`, `PickupDispatchResponse.java`, `PickupDispatchPageResponse.java`, `WorkerTaskPageResponse.java`, `AdminWorkerResponse.java`, `AdminWorkerPageResponse.java`, `AssignPickupRequest.java`, `FailPickupRequest.java` — define the dispatch queue/task and assignment/failure contracts.
5. `pickup/api/DispatchService.java` — implement manager-scope listing and transitions, same-ward active-worker validation, worker-owned task transitions, and transactional capacity release on failure.
6. `pickup/api/AdminDispatchController.java`, `WorkerTaskController.java`, `security/SecurityConfiguration.java` — expose role-guarded manager and active-worker routes.
7. `pickup/api/PickupResponse.java`, `PickupStatusEventResponse.java` — retain the citizen pickup response while exposing failure reasons without returning internal worker IDs in a citizen's history.
8. `DispatchServiceTests.java`, `CleanCityBackendApplicationTests.java` — cover ordered state transitions, scope, active worker eligibility, owned task authorization, capacity release and route roles.
9. `README.md` and this log — record the dispatch contract, remaining work and validation limits.

**Contract and security decisions:** Managers list pickups through `GET /api/admin/requests`; can list active verified workers with `GET /api/admin/workers`; then transition `PENDING → APPROVED → SCHEDULED → ASSIGNED` using explicit approve, schedule and assign routes. Assignment takes a stable `workerId` and permits only an active, verified worker in the pickup's exact municipality and ward. A pickup may be reassigned only before a worker starts the route; repeating an assignment to the same worker is idempotent. Manager reads/writes are tenant/ward scoped; each mutating pickup operation locks its row. Active workers see only their own date-filtered tasks and can advance `ASSIGNED → ON_THE_WAY → ARRIVED`, or fail an active task with a required reason. Failure, its audit event and reservation release occur in one transaction. Worker shifts, collection evidence/weights/OTP, manager provisioning, auto-assignment, cancellation/urgent/slot changes, vehicles, leave and operator flows are not part of this batch.

**Verification evidence:** The initial dispatch test run found test setup issues (incorrect expected exception scope and incomplete projection stubs); these were corrected. On 2026-11-29, `$env:JAVA_HOME='C:\\Program Files\\Java\\jdk-17.0.18'; mvn -B clean package` passed on Java 17 with 76 tests and no failures/errors. Docker was unavailable (`docker info` could not connect to the Docker Desktop Linux engine), so Flyway V7, MySQL foreign-key creation, Hibernate schema validation against V7 and live HTTP dispatch checks are not yet verified. The frontend remains mock-backed.

**Next step identified at this stage:** Implement a secure manager/admin provisioning path so the scoped admin APIs can be reached in a clean deployment, then add worker shift and collection evidence flows before removing frontend mock behavior. The provisioning path is recorded in section 14.

### 14. Secure administrator provisioning (2026-11-29)

**Goal:** Add a secure first-platform-admin bootstrap path and allow already trusted administrators to invite scoped city/ward administrators. Invitation links set a password and activate the invited account; the frontend's existing mock mode is unchanged.

**File/order responsibilities:**

1. `src/main/resources/db/migration/V8__admin_invitations.sql` — persist invitation token digests, inviter/target account references, expiry and consumption timestamps.
2. `identity/model/AdminInvitation.java`, `identity/repository/AdminInvitationRepository.java` — represent invitations and provide token-row locking and invalidation of prior invitations.
3. `identity/model/UserAccount.java` — activate a pending city/ward administrator only through the dedicated invitation-acceptance transition.
4. `identity/api/*AdminInvitation*`, `identity/api/AdminUsersController.java`, `identity/api/AdminUserProvisioningService.java` — implement scoped administrator listing, invitation/resend, and single-use acceptance.
5. `identity/api/AdminInvitationAcceptanceController.java`, `security/SecurityConfiguration.java` — serve a password setup page from the API origin, and permit the specific invite GET/POST routes while keeping CSRF protection on the POST.
6. `identity/email/VerificationEmailSender.java`, `SmtpVerificationEmailSender.java`, `EmailDeliveryConfiguration.java`, and `EmailVerificationService.java` — deliver invitation mail, fail explicitly when mail is disabled, and keep administrator invitations out of citizen/worker email-verification resend.
7. `identity/bootstrap/AdminPasswordHashCli.java`, `CleanCityBackendApplication.java` — generate a BCrypt-12 hash through a hidden interactive prompt, before Spring startup, for manually inserting the first `SUPER_ADMIN`.
8. `AdminUserProvisioningServiceTests.java`, `CleanCityBackendApplicationTests.java` — verify role/municipality restrictions, hashed single-use tokens, expiry, password byte limits, public page headers and CSRF behavior.
9. `README.md` and this log — record manual root provisioning, endpoint behavior, operational configuration and current validation limits.

**Contract and security decisions:** The first `SUPER_ADMIN` is intentionally inserted by an authorized operator after Flyway has created the database schema; there is no seeded privileged account or public super-admin creation endpoint. `SUPER_ADMIN` may invite `CITY_ADMIN` and `WARD_OFFICER`; `CITY_ADMIN` may invite `WARD_OFFICER` only within its own municipality. Ward assignments are validated against the selected municipality. Invitation tokens are random, stored only as SHA-256 digests, invalidated on resend, one-use and expire after `ADMIN_INVITATION_TTL` (default 24 hours). Invitees choose a password of at least 12 characters and no more than 72 UTF-8 bytes. The API-hosted form removes the token from browser history, has no external assets, uses no-store/referrer/CSP headers, and obtains a session CSRF token before acceptance. The API continues to use server-side sessions; no JWT, self-signup role selection, super-admin invitation or frontend mock conversion is introduced.

**Verification evidence:** On Java 17, `$env:JAVA_HOME='C:\\Program Files\\Java\\jdk-17.0.18'; .\\mvnw.cmd -B clean package` passed with 88 tests and no failures or errors. The suite includes 29 MVC tests and 10 provisioning service tests. The first compile exposed the newly expanded mail interface's missing disabled-mail implementation; it was added. A subsequent full run caught and corrected a resend-test fixture using the wrong account ID, then the clean package rerun passed. Docker was reported unavailable in the prior session, so Flyway V7/V8, Hibernate validation against the live MySQL schema, SMTP delivery and browser acceptance against a running API have not been verified. Verify the migrations and invitation flow against MySQL/Mailpit when Docker is available.

**Next step:** Add worker shift and collection evidence/weight/OTP workflows. Keep frontend mocks until the backend endpoints and integration checks are ready; then connect actual UI flows in deliberate slices.

## 15. Frontend API integration (2026-11-29)

**Goal and scope:** Replace frontend mocks only for workflows implemented by the backend, keep unsupported features as explicitly local demos, and update the developer handover with the actual integration sequence.

**Implementation order:**
1. Reused the session/auth, directory/address/capacity, pickup, worker application, dispatch and administrator API adapters. Cleared cached CSRF tokens after successful login and password changes because both operations may rotate the server session.
2. Routed App authentication through `GET /users/me`, server login/logout and unauthorized-session handling. Persisted user data is display metadata only. Worker sessions query their application before routing; non-active workers land on and are restricted to “My application.”
3. Routed citizen dashboard, pickup request/list/detail/schedule and profile screens to API data. Kept booking idempotency keys stable for unchanged retries, restricted rescheduling choices to currently available capacity, and distinguished unconfigured capacity from full slots.
4. Routed registration approvals, staff dispatch/task workflows, administrator invitations, slot capacity, and worker application/resubmission to backend screens. The worker application link is available to workers; city administrators can reach scoped administrator invitations.
5. Replaced the demo login presentation with real sign-in; removed the `VITE_MOCK` switch so complaints cannot accidentally call an unimplemented endpoint. The health indicator now checks `/api/health`; unsupported operational screens identify local demo data.
6. Updated the frontend README, handover/verification/component docs, backend README and this chronological log. Retired the old broad HTTP facade in favor of re-exports for implemented adapters; historical proposal files are labeled as such.

**Security and deliberate non-goals:** No JWT or browser-stored credential was introduced. The HttpOnly session cookie, CSRF token and server-side role/tenant checks remain authoritative. Complaints, rewards, notifications, centers, shifts/vehicles, collection completion/evidence, analytics and other unsupported workflows remain local demos or placeholders; no guessed backend routes were added.

**Verification evidence:** From `cleancity-frontend`, `npm test` passed all 48 tests and `npm run build` succeeded with Vite 5.4.21. The first build attempts exposed a JSX prop typo and Windows case-insensitive module-resolution collisions (`Collection`/`collection.mjs` and `Workflows.jsx`/`workflows.mjs`); both were corrected before the successful build. Dependency installation (`npm install --no-package-lock`) added 125 declared packages and reported 4 audit advisories (3 moderate, 1 high); no dependency upgrades were made in this integration task. A Vite browser smoke test loaded the home and sign-in screens, but API requests were blocked because `http://localhost:8080/api/health` returned 404 and no running Docker containers were listed; authenticated browser/API acceptance remains unverified.

**Next step:** Start the current Docker Compose backend/MySQL/Mailpit stack, validate registration/session/CSRF, booking idempotency and capacity, tenant denial, dispatch and administrator invitations in a browser, then add backend contracts for currently demo-only features before connecting them.

## 16. Worker shifts and evidence-backed collection completion (2026-11-29)

**Goal and scope:** Complete the worker's assigned-pickup lifecycle with persisted shifts, citizen code verification, measured/segregation data, private photo evidence and a worker collection history. Connect only these implemented APIs to the frontend. The user selected LocalStack for local S3-compatible storage; Kafka remains deferred.

**Implementation order and responsibilities:**

1. `pom.xml` and `src/main/resources/application.properties` — add Redis support, the MinIO Java SDK (used as an S3-compatible client), collection OTP, multipart-photo and storage settings.
2. `src/main/resources/db/migration/V9__worker_shifts_and_collection_evidence.sql` — add shift state, collection/evidence metadata and the `COLLECTED` event type.
3. `worker/model/WorkerShift.java`, `worker/repository/WorkerShiftRepository.java`, and `worker/api/WorkerShiftService.java`, `WorkerShiftController.java`, `WorkerShiftResponse.java` — persist and expose the authenticated worker's shift lifecycle.
4. Collection models/repositories under `pickup/model` and `pickup/repository`, then `pickup/api/CollectionVerificationService.java`, `RedisCollectionOtpStore.java`, `CollectionPhotoValidator.java`, `S3CompatibleCollectionEvidenceStorage.java`, `CollectionPersistenceService.java` and `CollectionCompletionService.java` — implement OTP limits, photo signature validation, private object writes/cleanup and transactional completion.
5. `pickup/api/DispatchService.java`, `WorkerTaskController.java`, storage configuration, email delivery and `common/api/ApiExceptionHandler.java` — enforce active-shift preconditions for worker transitions, issue citizen codes, accept multipart completion and return explicit API failures.
6. `src/main/java/com/cleancity/pickup/api/*` and `worker/api/*` focused tests plus `CleanCityBackendApplicationTests.java` — cover shift gates, OTP and photo validation, completion persistence, capacity release, route authorization and worker history.
7. `cleancity-frontend/src/api/staffApi.js`, `features/backend/WorkerCollectionForm.jsx` and `StaffApiWorkspace.jsx` — connect shift controls, code request/completion and history without replacing unrelated demo-only screens.
8. `docker-compose.yml`, `.env.example`, backend/frontend READMEs and handover docs — describe local dependencies, endpoint contract, setup and remaining acceptance checks.

**Contract and security decisions:** Workers read/start/end shifts through `GET /api/worker/shift`, `POST /api/worker/shift/start` and `POST /api/worker/shift/end`. Route, arrival, failure and collection transitions require an active shift. A shift cannot end while any assigned, on-the-way or arrived pickup remains open. After arrival, `POST /api/worker/tasks/{id}/collection-code` emails a six-digit OTP with a five-minute Redis TTL, 60-second resend cooldown and five failed-attempt limit. Redis stores only a pickup-bound HMAC-SHA-256 digest; the raw code is not returned by the API.

Completion uses multipart `POST /api/worker/tasks/{id}/collection`: JSON `details` contains the code, a positive weight (maximum 999999.99 kg, two decimals) and `CORRECT`/`MIXED` segregation status. It requires 1–5 before and 1–5 after JPEG/PNG/WebP photos, each at most 10 MiB. The server checks file signatures and does not trust filenames. A successful transaction stores collection/evidence metadata, marks the pickup `COLLECTED`, writes its audit event and releases reserved slot capacity. Object keys are private and are never exposed to the frontend. If database persistence fails after an upload, uploaded objects are removed best-effort; cleanup failures are logged. OTP deletion after commit is best-effort because the completed pickup cannot be collected again and Redis expires the digest.

**S3 storage:** Compose runs pinned `localstack/localstack:4.7.0` with only S3 enabled, persistence on, a named data volume and a loopback-only port 4566. The backend uses `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` and `S3_BUCKET`; LocalStack uses dummy local credentials. `S3CompatibleCollectionEvidenceStorage` uses AWS SDK for Java v2 with path-style access, which supports Supabase's `/storage/v1/s3` endpoint, and creates the private bucket on first upload when configured. Production must use a tested S3-compatible provider, private bucket and least-privilege credentials; LocalStack is local development infrastructure only.

**Verification evidence:** On 2026-11-29, Java 17 `.\mvnw.cmd -B clean package` passed with 106 tests and no failures/errors. `npm test` passed 48 frontend tests and `npm run build` passed (with the existing Vite chunk-size warning). `docker compose --env-file .env.example config --quiet` passed, and the pinned LocalStack image tag was confirmed to exist. A disposable LocalStack container returned S3 health as available; the MinIO Java SDK created a bucket, uploaded an object and read its metadata successfully. The smoke container was stopped and removed. Maven printed a non-fatal 401 while attempting to read optional Flyway GitHub metadata; the build completed successfully.

**Not verified:** The full application Compose stack was not started. Therefore Flyway V9 against MySQL, Redis OTP behavior, SMTP delivery, LocalStack persistence across restarts, object cleanup on database failure and end-to-end browser acceptance remain outstanding. The isolated SDK smoke test confirms basic S3 operations only. The final verification doc lists the required acceptance sequence. Kafka, citizen-facing evidence retrieval, production media lifecycle/retention, scanning/redaction and unrelated unsupported features remain out of scope.

### 17. Full local stack verification (2026-11-29)

**Scope:** Start the complete development dependency stack and verify that the backend image builds, migrations apply, infrastructure services respond, and public HTTP endpoints are reachable.

**Configuration:** Added the missing local Redis, OTP-secret and S3-compatible values to the ignored `.env` file. No real credentials or production secrets were created or committed.

**Verification evidence:** `docker compose up --build -d` started MySQL, Redis, Mailpit, LocalStack and the backend. All five containers became running/healthy. Backend startup logs showed Flyway migrating V7–V9 on MySQL 8.4 and completed with schema version 9. `docker compose ps` confirmed loopback-only published ports. Live checks passed:

- `GET http://localhost:8081/api/health` -> `{"status":"UP"}`
- `GET http://localhost:8081/actuator/health` -> status `UP`
- `GET http://localhost:8081/api/public/municipalities` -> Bhopal and Indore demo municipalities
- Redis authenticated ping -> `PONG`
- LocalStack S3 health -> `s3: available`
- Flyway history -> V7, V8 and V9 applied successfully

**Remaining live verification:** SMTP message delivery, Redis OTP issue/attempt limits, LocalStack persistence across container restarts, database-failure object cleanup, authenticated browser workflows and end-to-end collection evidence submission remain outstanding. Kafka and unsupported citizen-facing evidence retrieval remain out of scope.

### 18. Password recovery and account deletion requests (2026-11-29)

**Implemented:** Added Flyway V10 with hashed password-reset token storage and DPDP-style account-deletion request records. Added CSRF-protected public forgot/reset routes and an authenticated deletion-request route.

- `POST /api/auth/forgot-password` returns the same anti-enumeration response for unknown, unverified and eligible accounts.
- `POST /api/auth/reset-password` validates a SHA-256 hashed one-time token, updates the password, consumes the token and invalidates active sessions.
- `POST /api/users/me/delete-request` creates or preserves one pending deletion request for the authenticated account.
- The frontend now provides forgot-password, reset-password hash routing and profile deletion-request screens.

**Verification:** Java 17 clean backend build passed all 106 tests. Frontend tests passed all 48 tests and the production build passed. Flyway V10 was applied successfully to live MySQL and both new tables were confirmed. Live health was `UP`; forgot-password returned the generic eligible-account response and deletion returned 401 when anonymous. LocalStack healthcheck accepted both `running` and `available` lifecycle states and the service was healthy.

### 19. Citizen complaints vertical (2026-11-29)

**Implemented:** Added Flyway V11 for complaint records and unique citizen upvotes. Added citizen-only create/list/detail/nearby/upvote/reopen/remind/rating APIs and server-side municipality/ownership enforcement.

- Complaints require a verified authenticated citizen and derive municipality/ward from the session.
- Severity is normalized and restricted to LOW/MEDIUM/HIGH/CRITICAL.
- Nearby search uses municipality scope and a 50-metre coordinate check.
- Upvotes require a unique complaint/citizen pair and cannot target the owner's own complaint.
- Reopen is restricted to resolved complaints owned by the caller; reminder is owner-only and limited once per hour; rating is owner-only, resolved-only and one-time.

**Verification:** Clean Java build passed 110 tests including four focused complaint service cases. Frontend tests passed 48 tests and the production build passed. Live MySQL confirmed Flyway V11 and the `complaints`/`complaint_upvotes` tables. Live backend health was `UP`, and anonymous complaint create/list requests returned `401`.

**Follow-up live verification (2026-11-29):**

- Corrected [cleancity-frontend/.env.development](../cleancity-frontend/.env.development) and [.env.example](../cleancity-frontend/.env.example) to use the live local API port `http://localhost:8081/api`.
- Restarted Vite directly with `npx vite --host 127.0.0.1`; the app loaded successfully at `http://localhost:5173/` and displayed the public CleanCity home page. Browser session bootstrap reached `GET /api/users/me` correctly and received the expected unauthenticated `401` for an anonymous session.
- A CSRF-authenticated citizen registration request returned the generic acceptance response. Mailpit received one verification message addressed to `mailpit1795963266@example.test`, with subject `Verify your CleanCity account` and a verification URL for API port 8081.
- Redis passed a read/write smoke test and a `SETEX 30` TTL smoke test; the key reported a 30-second remaining TTL.
- LocalStack S3 health remained available after restart. The project’s MinIO SDK signed, created a test bucket and uploaded/stat-read `persistence.txt` successfully. A subsequent container restart returned `NoSuchBucket` for that bucket, so the named-volume persistence configuration remains unverified/failed and must not be reported as working.
- No automated account/password, authenticated booking, dispatch or evidence-completion browser flow was completed in this batch. These remain acceptance-test items.

## Production deployment foundation

**Prepared:** Documented the selected Vercel frontend + always-on Render backend topology with Aiven MySQL/Kafka, Redis Cloud and private Supabase Storage. Added an operator-facing deployment runbook that uses secret names only, requires same-site custom HTTPS hostnames for session cookies, and lists staging and go-live gates. Kafka and browser realtime are explicitly marked as not implemented.

**Changed:** Added Flyway V12 for Spring Session JDBC tables, disabled session schema auto-initialization by default and in the `prod` profile, retained schema initialization in the local `dev` profile, and enabled production-secure cookies and Redis TLS defaults. Added Redis username/TLS configuration knobs for Redis Cloud. Configured the existing MinIO S3-compatible evidence adapter for provider region and controlled bucket creation; production fails rather than attempting to create an unprovisioned private Supabase bucket.

**Verification:** The Java 21 Docker image build passed all 112 backend tests. The rebuilt local backend started on Java 21, the API health endpoint returned `UP`, and local MySQL recorded Flyway V12 as successful. The two storage tests verify that production does not create missing buckets and that local development still creates its local bucket. Maven reported an unrelated Flyway private-repository metadata HTTP 401 warning but the build succeeded.

**Pending:** The host itself still has Java 17, but container validation on Java 21 passed. No GitHub repository URL, custom domain or cloud provider project details have been supplied. Supabase/Aiven/Redis Cloud connectivity and realtime are not yet implemented or verified. Do not deploy until cloud wiring, realtime implementation and production acceptance gates in `DEPLOYMENT-RUNBOOK.md` are complete.

## TiDB Cloud Starter selected for the free demo

**Decision:** Use TiDB Cloud Starter as the MySQL-compatible free-demo database instead of provisioning Aiven MySQL. Keep Aiven Kafka deferred until the realtime event flow is implemented. The runbook now documents Starter's free-tier constraints, TLS connection handling, public-endpoint firewall caution and the dashboard-provided JDBC credentials. The backend HikariCP pool defaults to a five-minute maximum connection lifetime to stay below TiDB's documented connection lifetime.

**Caveat:** TiDB compatibility is not identical to MySQL. The existing Flyway migrations have only been validated against local MySQL; run them against a real TiDB Starter instance and verify application startup before deployment. Cloud credentials and services have not been provisioned.

## Ongoing change-log format

For each new implementation batch, append a dated heading and list:

1. User-visible scope and prerequisites.
2. File order (build/dependency/config/schema/domain/service/controller/test/docs).
3. Important security/data decisions and deliberate non-goals.
4. Exact commands run and pass/fail results, including environment blockers.
5. Next concrete step; do not claim unrun tests or integrations passed.
