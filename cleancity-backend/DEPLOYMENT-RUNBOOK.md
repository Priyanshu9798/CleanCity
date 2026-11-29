# CleanCity deployment runbook

This is the staged path for deploying the current application with Vercel, Render,
TiDB Cloud Starter, Redis Cloud and Supabase. Aiven Kafka is reserved for the
realtime implementation phase. This is not a declaration that the app is
production-ready: several screens are still demo-only, Kafka and browser realtime
are not implemented, and the production acceptance/security gates below must pass
first.

## Target topology

- **Frontend:** Vercel static Vite build.
- **Backend:** a Render web service running the backend container. Render's free
  service is demo-only because it sleeps; reliable production needs an always-on
  paid service.
- **Database:** TiDB Cloud Starter, using its MySQL-compatible protocol.
- **Event broker:** Aiven Kafka when the realtime implementation is ready; it is
  not used by the current application.
- **Short-lived state:** Redis Cloud.
- **Private collection media:** Supabase Storage, accessed only by the backend
  through the S3-compatible API.
- **DNS:** use two HTTPS origins under the same custom domain, for example
  `app.example.org` and `api.example.org`. The app uses credentialed HttpOnly
  session cookies; unrelated provider hostnames can be treated as cross-site by
  browsers and break cookie-based sign-in.

## Free-tier constraints (checked November 29, 2026)

Free accounts do not mean every service can run free or reliably:

- [TiDB Cloud Starter](https://docs.pingcap.com/tidbcloud/tidb-cloud-starter-overview/)
  is the selected free-demo database. Its free quotas include 5 GiB row storage,
  5 GiB columnar storage and 50 million Request Units per month; quota exhaustion
  can prevent new connections. It is MySQL-compatible, not identical to MySQL,
  so validate every Flyway migration and application startup against a real
  Starter instance before relying on it. This replaces Aiven MySQL because its
  free tier stopped accepting new services in November 2026.
- TiDB Starter public endpoints require careful firewall configuration. New
  instances allow all public IPs by default; follow the
  [firewall guide](https://docs.pingcap.com/tidbcloud/configure-serverless-firewall-rules-for-public-endpoints/),
  remove that rule and allow the current
  [Render outbound IP ranges](https://render.com/docs/outbound-ip-addresses)
  for the selected region. Those ranges are shared rather than dedicated, so
  this setup is for synthetic demo data only, not personal or production data.
- TiDB may terminate client connections after 30 minutes. The application uses
  a five-minute HikariCP maximum connection lifetime by default.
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

1. Do not send passwords, API keys, database URLs containing passwords, or
   private certificates in chat.
2. Create staging projects/services first in Vercel, Render, TiDB Cloud, Redis
   Cloud and Supabase. Keep staging data synthetic and separate from any
   production data. Defer Aiven Kafka provisioning until its realtime code is
   ready to test.
3. In Supabase, create a **private** bucket for collection evidence and generate
   server-side S3 credentials with the narrowest available access. The browser
   must never receive those credentials or a Supabase service-role key.
4. In TiDB Cloud, create a Starter instance and database, configure its public
   endpoint firewall to allow Render's outbound ranges, and copy the generated
   TLS connection details using the
   [public connection guide](https://docs.pingcap.com/tidbcloud/connect-via-standard-connection-serverless/).
   Do not use the default allow-all rule for anything beyond an isolated
   synthetic-data demo.
5. Configure the shared-domain HTTPS hostnames before testing login. Set the exact
   frontend origin (no wildcard) as the backend `FRONTEND_ORIGIN`.
6. Add configuration values directly to Render's environment/secret settings and
   Vercel's environment settings. Do not commit `.env` files.

## Phase 2 — Backend runtime configuration

Configure these values in Render (names only here; put actual values in the
provider dashboard):

| Variable | Purpose |
| --- | --- |
| `PORT` | Render-provided listen port |
| `DB_URL` | TiDB Starter JDBC URL copied from its dashboard, with TLS verification enabled |
| `DB_USERNAME`, `DB_PASSWORD` | Exact TiDB username (including its instance prefix) and database password |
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

Use the JDBC/TLS connection details supplied by TiDB Cloud; do not disable
certificate validation to make a connection succeed. The application defaults
`spring.datasource.hikari.max-lifetime` to `300000` ms; only override
`DB_CONNECTION_MAX_LIFETIME` if the provider's guidance requires it. Use Redis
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
