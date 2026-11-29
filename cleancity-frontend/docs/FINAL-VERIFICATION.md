# Frontend verification status

The application has a working API integration slice, but is not a production release. The support matrix and run prerequisites are in the [frontend README](../README.md); the detailed sequence and security decisions are in the backend [developer log](../../cleancity-backend/DEVELOPER-LOG.md).

## Connected workflows
- Session login/restoration/logout and authenticated user profile.
- Citizen/worker registration, verification email resend and worker application lifecycle.
- Citizen profile/password/address maintenance and pickup create/list/detail/cancel/reschedule.
- Worker application decisions, manager dispatch and worker route/arrival/failure transitions.
- Worker shift start/end, citizen-code verification, evidence-backed collection completion and worker collection history.
- Administrator invitations and manager slot-capacity configuration.
- Citizen complaint create/list/detail, nearby duplicate lookup, upvote, reopen, reminder and resolved rating.

All access control is enforced by the API; route/menu checks are navigation only. The session cookie is HttpOnly and write requests use CSRF protection. Pickup create retries use an idempotency key.

## Still demo-only or unavailable
Rewards, notifications, analytics, center fixtures, vehicles, citizen-facing evidence retrieval, admin complaint resolution, and other features without backend endpoints remain local demo data or explicit placeholders. The frontend must not present those as server-backed or accept real personal data for them.

## Acceptance checklist
1. Register a citizen and worker; verify email through Mailpit; confirm unverified sign-in is rejected.
2. Log in, refresh, and sign out; confirm `/api/users/me` controls restored identity and a rejected session is cleared.
3. Add/edit/remove an address; book with configured capacity; retry the same booking; cancel and reschedule; confirm server-owned history and capacity.
4. Approve a verified worker application; dispatch an eligible pickup; exercise assigned/on-the-way/arrived/failure transitions and active-shift enforcement.
5. Start and end a worker shift; verify it cannot end while open tasks remain. Request a citizen code, complete a pickup with weight, segregation and before/after photos, then confirm worker history and private S3-compatible evidence persistence.
6. Invite scoped administrators and verify municipality/ward constraints and invitation delivery.
7. Attempt cross-user and cross-tenant resource access; confirm backend 401/403/404 behavior.
8. Verify HTTPS cookie settings, explicit credentialed CORS origins, mobile layout, keyboard access and backend-unavailable behavior.

The browser checklist requires Docker, MySQL, Redis, LocalStack S3 and Mailpit; it is not implied by unit tests or a successful production build.

## Latest local validation
- `npm test`: 48 tests passed.
- `npm run build`: passed with Vite 5.4.21.
- `npm install --no-package-lock`: installed declared dependencies; npm reported 4 audit advisories (3 moderate, 1 high). No dependency remediation was included in this task.
- Backend Java 17 `mvn -B clean package`: 106 tests passed.
- Docker Compose configuration parsed successfully with `.env.example`; the pinned `localstack/localstack:4.7.0` image tag exists.
- A disposable LocalStack container passed S3 health, bucket creation, object upload and metadata checks using the MinIO Java SDK.
- Full-stack integration was not verified: the application Compose stack was not started, so MySQL V9 execution, Redis OTP delivery/limits, Mailpit email delivery, LocalStack persistence across restarts and browser acceptance remain outstanding. Prior Vite smoke coverage loaded the home and sign-in screens, but authenticated browser/API acceptance was not completed.
