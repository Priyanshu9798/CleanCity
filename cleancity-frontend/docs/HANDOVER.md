# CleanCity frontend handover

## Current status
The UI now uses the Spring Boot API for session authentication, registration and verification, citizen profile/password/address management, pickup booking and scheduling, worker application review/resubmission, pickup dispatch, shift state, worker task transitions, citizen-verified collection completion and worker collection history, administrator invitations, and slot capacity. See the [frontend README](../README.md) for the concise support matrix and run instructions; see the backend [developer log](../../cleancity-backend/DEVELOPER-LOG.md) for chronological implementation details.

The backend session cookie is HttpOnly. Authenticated screens are rendered only after `/api/users/me` validates the browser session. Unsafe requests obtain a CSRF token from the backend. Do not treat persisted Zustand profile data or frontend route guards as authentication or authorization.

## Local run and verification
1. Start the backend and MySQL using the instructions in [backend README](../../cleancity-backend/README.md).
2. Set `VITE_API_URL` to the backend API base URL if it differs from `http://localhost:8080/api`.
3. Run `npm install`, `npm test`, `npm run build`, then `npm run dev` from the frontend directory.
4. Register and verify a citizen or worker account using the local Mailpit inbox. The first `SUPER_ADMIN` must be provisioned by the backend procedure; no demo credentials are provided.

## Local demo-only features
Citizen complaint create/list/detail and owner actions are now backend-persisted. Rewards, notifications, analytics, recycling-center fixtures, fleet/vehicle workflows, citizen-facing evidence retrieval and other unsupported screens still use local browser data or are unavailable. They are not backend-persisted or safe for real personal information. `VITE_MOCK` has been removed; unsupported workflows do not switch to guessed server routes. The old `api/contracts.mjs` and proposal documents are historical references, not supported endpoint catalogs.

## Remaining verification
Run the frontend test suite and production build after source changes. Browser acceptance against a running API/MySQL/Redis/LocalStack S3/Mailpit setup, cross-role and cross-municipality denial checks, and production HTTPS/CORS/session-cookie checks remain required before deployment. Citizen-facing evidence retrieval, complaints, rewards, notifications, vehicle/fleet management, production media lifecycle and password reset still need backend contracts.
