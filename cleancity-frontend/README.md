# CleanCity frontend

React/Vite frontend for the CleanCity Spring Boot backend. This is an incremental integration, not a production-ready municipal service.

## Run locally
1. Follow [backend setup](../cleancity-backend/README.md) to start Spring Boot, MySQL, Redis, LocalStack S3 and Mailpit.
2. From this directory, install dependencies and start Vite:

   ```powershell
   npm install
   npm run dev
   ```

3. The default API base URL is `http://localhost:8080/api`. Override it in `.env.development` with `VITE_API_URL` if the backend uses another origin.
4. Create an account and follow its verification email in Mailpit. No demo credentials are provided or accepted by the backend. The first `SUPER_ADMIN` must be provisioned by following the backend instructions.

## Connected backend workflows
- Session login/restoration/logout; user profile and password change.
- Citizen and worker registration, verification resend, municipality and ward lookup.
- Citizen address CRUD and pickup slot availability, create/list/detail/cancel/reschedule.
- Worker application viewing/resubmission and scoped municipal review decisions.
- Pickup queue, approval, scheduling, worker assignment and worker task route/arrival/failure transitions.
- Worker shift start/end, with server-side protection against ending a shift with open tasks.
- Worker collection completion with citizen email OTP, positive weight, segregation state, before/after photos, and a completed-collection history list.
- Administrator invitations and manager slot-capacity configuration.

The UI validates persisted display metadata against `GET /api/users/me` before rendering authenticated routes. The HttpOnly session cookie is authoritative; CSRF tokens are obtained for unsafe requests, and backend role/tenant checks remain the security boundary. Pickup creation reuses its idempotency key for retries of an unchanged request.

## Local demo-only workflows
Complaints, rewards, notifications, analytics, recycling-center fixtures, fleet/vehicle management, citizen-facing evidence retrieval, and other features without backend endpoints remain local browser demos or explicit placeholders. The status indicator labels these as unsupported/demo-only. They are not stored on the backend; do not enter real personal data. `VITE_MOCK` has been removed so unsupported features cannot be switched to guessed API routes accidentally.

## Verify and read more
Run `npm test` for the frontend domain tests and `npm run build` for a production bundle. Browser acceptance against a running MySQL-backed API and SMTP/Mailpit setup remains necessary. The [frontend handover](docs/HANDOVER.md), [backend integration handover](docs/BACKEND-HANDOVER.md), and chronological [backend developer log](../cleancity-backend/DEVELOPER-LOG.md) describe the implementation and remaining work. Historical DTO proposals and the old screen inventory are not supported endpoint or completion claims.
