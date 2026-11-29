# CleanCity backend integration handover

This document supersedes the earlier proposed migration plan. The implemented backend contracts, configuration and security notes are documented in [the backend README](../../cleancity-backend/README.md). Historical DTO examples are in [API-DTO-PROPOSALS.md](./API-DTO-PROPOSALS.md) and must not be treated as live endpoints.

## Integrated verticals
1. Identity: session login/logout, `/users/me`, citizen/worker registration and verification.
2. Citizen account: profile/password, addresses and public municipality/ward directory.
3. Pickup: slot availability, idempotent creation, list/detail/cancel/reschedule.
4. Worker applications: own application/resubmission and scoped manager approvals.
5. Dispatch: manager pickup queue/approval/scheduling/assignment and worker assigned-task transitions.
6. Operations: scoped administrator invitations and slot capacity management.
7. Worker operations: shift start/end, active-shift task enforcement, collection OTP, required weight/segregation and private before/after evidence uploads.
8. Collection records: worker-only completed collection history.

Frontend adapters are in `src/api/authApi.js`, `accountApi.js`, `pickupApi.js` and `staffApi.js`; the entry point `backend.js` re-exports only these implemented adapters. Authenticated screens validate the server session before rendering, and server-side authorization remains authoritative.

## Pending backend contracts
No endpoint is currently implemented for complaint lifecycle/evidence, rewards, notifications, citizen-facing collection evidence retrieval, vehicles, holidays, operator centers/materials/reviews, live GPS, password reset or fleet management. Their existing UI/data is explicitly local demo behavior; do not wire it to routes copied from proposal documents.

## Operational verification still required
Start the backend with MySQL, Redis, LocalStack S3 and Mailpit, then perform browser acceptance for verification email, session/CSRF behavior, booking idempotency/capacity, cross-tenant denial, worker shift/collection completion, S3 evidence persistence and admin invitation scopes. Confirm production HTTPS, cookie settings, explicit CORS origin, SMTP credentials, Redis secret and least-privilege storage credentials before deployment. The local demo database and mock records are not production data.
