# Engineering guide

## Data flow
App owns page/hash navigation and validates persisted display metadata against the backend session before rendering protected routes. Zustand is not an authentication authority. Implemented workflows call the Spring Boot API through `authApi`, `accountApi`, `pickupApi` and `staffApi`; `mock.js` remains only for unsupported local demo features. The old domain modules and `Workspace` continue to power those demos and must not be presented as server-persisted records.

## Component responsibilities
- App: shell, citizen workflow, login and shared navigation. Still a large component; split by route before production.
- Workspace: role-specific operational forms and lists; audit records on successful mutation.
- Advanced: SLA review, reassignment preview/confirmation, holiday management.
- Calendar: local month/day selection, records supplied by parent.
- Charts: date filtering and status aggregation; no fabricated time series.
- Badges: derived milestones; not a server-issued reward ledger.
- Search: filters pages and scoped pickup/complaint records; command shortcut handled in App.
- Tour: local onboarding step index, persisted completion by role.
- Accessibility: browser preferences and CSS overrides.
- Skeleton: simulated loading state, not network latency measurement.
- ConnectionStatus: polls the public Spring Boot health endpoint and tracks browser network state.
- ErrorBoundary: render failure recovery; does not catch asynchronous event errors.
- MapView: external OSM embed, no actual GPS feed.

## Spring Boot migration
Use the backend README and controllers as the source of truth for live endpoint contracts; `api-endpoints.txt` and `API-DTO-PROPOSALS.md` are historical planning material. Backend authorization, ownership, CSRF, capacity and booking idempotency are authoritative. Complaints, rewards, notifications, citizen-facing evidence retrieval, vehicles, operator workflows and live tracking still need backend contracts and tests. Do not deploy localStorage demo data as a public service.

## Verification
Run `npm test` and `npm run build` in `cleancity-frontend`. Browser acceptance still requires a running MySQL-backed backend and Mailpit: test registration/verification, session/CSRF rotation, tenant isolation, booking retries/capacity, dispatch, and administrator invitations. Unit tests cover local domain logic; they do not prove live API integration or production authorization.
