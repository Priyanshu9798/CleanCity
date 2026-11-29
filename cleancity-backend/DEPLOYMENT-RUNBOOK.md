# CleanCity deployment runbook

This is the staged path for deploying the current application with Vercel, Render,
Aiven, Redis Cloud and Supabase. It is not a declaration that the app is production
ready: several screens are still demo-only, Kafka and browser realtime are not
implemented, and the production acceptance/security gates below must pass first.

## Target topology

- **Frontend:** Vercel static Vite build.
- **Backend:** an always-on Render web service running the backend container. Do
  not use a sleeping/free service for a session-based municipal application.
- **Database and event broker:** Aiven MySQL and Kafka.
- **Short-lived state:** Redis Cloud.
- **Private collection media:** Supabase Storage, accessed only by the backend
  through the S3-compatible API.
- **DNS:** use two HTTPS origins under the same custom domain, for example
  `app.example.org` and `api.example.org`. The app uses credentialed HttpOnly
  session cookies; unrelated provider hostnames can be treated as cross-site by
  browsers and break cookie-based sign-in.

## Free-tier constraints (checked November 29, 2026)

Free accounts do not mean every service can run free or reliably:

- [Aiven MySQL free tier](https://aiven.io/docs/products/mysql/concepts/mysql-free-tier)
  stopped accepting new services on November 6, 2026. Remaining free MySQL
  services are scheduled to stop and have their data deleted on December 21,
  2026. Aiven's 30-day trial can be used for temporary testing, but services
  power off when the trial ends without payment. Keeping MySQL on Aiven beyond
  that requires its paid Developer plan; otherwise choose another MySQL host
  before provisioning.
- [Aiven free Kafka](https://aiven.io/docs/products/kafka/free-tier/kafka-free-tier)
  is for learning/prototypes, has limited throughput and topics, no SLA, and
  can power off when idle.
- [Render free web services](https://render.com/docs/free) are explicitly not
  recommended for production: they sleep after 15 minutes without inbound
  traffic and take about a minute to wake. Use this only for a demo.
- [Redis Cloud free](https://redis.io/docs/latest/operate/rc/subscriptions/)
  provides 30 MB and 30 concurrent connections; it is intended for training
  and prototyping rather than high availability.
- [Supabase Storage free](https://supabase.com/docs/guides/storage/pricing)
  includes 1 GB, with a [50 MB per-file maximum](https://supabase.com/docs/guides/storage/uploads/file-limits).
  This is enough for limited photo testing, not an unlimited media service.
- [Vercel Hobby](https://vercel.com/docs/plans/hobby) is free, but check its
  personal/non-commercial eligibility before using it for a public municipal
  service.

The current upload workflow supports validated JPEG/PNG/WebP collection photos
only. Video upload is not implemented; do not accept resident or worker videos
until authorization, size/type limits, malware handling, retention and deletion
behavior are explicitly designed.

## Phase 1 — Repository and provider setup

1. Provide the GitHub repository URL when ready. Do not send passwords, API keys,
   database URLs containing passwords, or private certificates in chat.
2. Create staging projects/services first in Vercel, Render, Aiven, Redis Cloud and
   Supabase. Keep staging data synthetic and separate from any production data.
3. In Supabase, create a **private** bucket for collection evidence and generate
   server-side S3 credentials with the narrowest available access. The browser
   must never receive those credentials or a Supabase service-role key.
4. Configure the shared-domain HTTPS hostnames before testing login. Set the exact
   frontend origin (no wildcard) as the backend `FRONTEND_ORIGIN`.
5. Add configuration values directly to Render's environment/secret settings and
   Vercel's environment settings. Do not commit `.env` files.

## Phase 2 — Backend runtime configuration

Configure these values in Render (names only here; put actual values in the
provider dashboard):

| Variable | Purpose |
| --- | --- |
| `PORT` | Render-provided listen port |
| `DB_URL` | Aiven MySQL JDBC URL with TLS enabled |
| `DB_USERNAME`, `DB_PASSWORD` | Least-privilege Aiven database account |
| `FRONTEND_ORIGIN` | Exact HTTPS Vercel/custom-domain origin |
| `SESSION_COOKIE_SECURE` | `true` in staging and production |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `SPRING_SESSION_JDBC_INITIALIZE_SCHEMA` | Set to `never`; Flyway V12 provisions session tables |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_USERNAME`, `REDIS_PASSWORD`, `REDIS_SSL` | Redis Cloud connection; TLS enabled |
| `COLLECTION_OTP_HASH_SECRET` | Random high-entropy secret, at least 32 bytes |
| `EMAIL_ENABLED`, `EMAIL_FROM`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS` | Transactional email provider |
| `PUBLIC_API_URL` | Public HTTPS API origin used in email links |
| `S3_ENDPOINT`, `S3_REGION`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET` | Private Supabase Storage S3-compatible access |
| `S3_CREATE_BUCKET` | `false` in staging/production; create the private bucket in Supabase first |

Use the TLS connection details and CA guidance supplied by Aiven for MySQL; do
not disable certificate validation to make a connection succeed. Use Redis
Cloud's TLS endpoint and credentials. Configure health checks against
`/actuator/health`.

The backend Maven target and multi-stage Docker image use Java 21. The Docker
image build runs the Maven test suite before packaging.

## Phase 3 — Frontend

1. Connect the GitHub repository to Vercel and set the project root to
   `cleancity-frontend`.
2. Set the build command to `npm run build`, output directory to `dist`, and
   `VITE_API_URL` to the HTTPS API base URL ending in `/api`.
3. Set the production frontend origin in Render as `FRONTEND_ORIGIN`; configure
   the Vercel custom domain under the same parent domain as the API hostname.
4. Redeploy both services after changing origins. Verify CSRF bootstrap, login,
   refresh/session restoration, logout and expired-session behavior in a real
   browser.

## Phase 4 — Realtime and Kafka (not implemented yet)

Kafka and WebSocket/STOMP are not present in the current code. Kafka is an
internal event backbone; a separate authenticated WebSocket connection is needed
to deliver authorized updates to browser clients. Before production use:

1. Define versioned event contracts and persistence/outbox behavior for pickup
   status changes, worker location/shift updates, complaint activity and user
   notifications.
2. Add Kafka TLS/SASL configuration and validate producer/consumer recovery,
   retries, duplicate delivery and dead-letter handling.
3. Add session-authenticated WebSocket endpoints, origin checks, CSRF protection
   and per-user/municipality authorization. Never authorize a topic from a
   browser-supplied tenant or user ID.
4. Add focused integration tests and connect UI screens only after the backend
   event contracts and authorization rules are tested.

## Phase 5 — Go-live gates

- Pass the Java 21 backend image build/tests, frontend tests and production build.
- Resolve dependency/security findings and perform an independent security review.
- Complete live tests for registration/email verification, password recovery,
  booking concurrency, dispatch authorization, worker collection, Redis OTP
  limits, private evidence upload/access and account deletion review.
- Confirm Flyway backup/restore and rollback procedures, SMTP deliverability,
  observability/alerts, rate limits, privacy/retention policy and incident owner.
- Replace/disable unsupported demo-only workflows before inviting real residents.
- Deploy staging and test with synthetic accounts before production DNS cutover.

## Never put credentials in the repository

Use the provider dashboards for secret values. If a credential is accidentally
committed or pasted into an unsafe place, revoke and rotate it. The Vite
`VITE_*` variables are public browser configuration and must never contain
credentials.
