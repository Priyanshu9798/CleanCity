# Proposed Spring Boot DTOs — not implemented contracts

The original route inventory is `api-endpoints.txt`. Existing adapters are in `src/api`. These examples are design proposals, not server responses or complete endpoint coverage. The backend must derive identity and municipality from authenticated claims, not trust client fields. Current UI uses labels for addresses and slots; migrate to IDs deliberately.

| Method and path | Proposed request JSON | Proposed response JSON |
|---|---|---|
| POST /auth/login | `{"email":"citizen@example.com","password":"example"}` | `{"accessToken":"...","refreshToken":"...","user":{"id":"u1","role":"CITIZEN","municipalityId":1}}` |
| POST /addresses | `{"label":"Home","address":"Example street","wardId":48}` | `{"id":"a1","label":"Home","address":"Example street","wardId":48}` |
| GET /slots/availability?wardId=48&date=2026-12-01 | none | `[{"slot":"Morning","remaining":5}]` |
| POST /pickup-requests | `{"addressId":"a1","category":"Wet","date":"2026-12-01","slot":"Morning","notes":""}` | `{"id":"WP-1001","status":"PENDING"}` |
| PATCH /pickup-requests/{id}/reschedule | `{"date":"2026-12-02","slot":"Afternoon"}` | `{"id":"WP-1001","status":"PENDING","date":"2026-12-02"}` |
| PATCH /admin/requests/{id}/assign | `{"workerId":"w1"}` | `{"id":"WP-1001","status":"ASSIGNED"}` |
| POST /worker/tasks/{id}/collect | `{"kg":12.5,"segregated":true,"beforeMediaIds":["m1"],"afterMediaIds":["m2"]}` | `{"id":"WP-1001","status":"COLLECTED"}` |
| POST /complaints | `{"category":"Overflowing bin","description":"Example","lat":23.2,"lng":77.4,"mediaIds":["m3"]}` | `{"id":"CMP-1001","status":"OPEN"}` |
| POST /pickup-requests/{id}/rating | `{"stars":5,"comment":"Good"}` | `{"stars":5,"comment":"Good"}` |
| POST /rewards/redeem | `{"voucherId":"v1"}` | `{"redemptionId":"r1","balance":120}` |
| POST /media/upload | multipart file | `{"id":"m1","url":"https://example.invalid/media/m1"}` |

These examples are historical proposals and many paths/DTOs do not exist in the backend. Do not copy them into the frontend as working APIs: implemented adapters and live endpoint contracts are listed in the [backend integration handover](./BACKEND-HANDOVER.md) and [backend README](../../cleancity-backend/README.md). The application uses HttpOnly session cookies and CSRF protection; it has no `VITE_MOCK` mode. Unsupported workflows remain local demos until an endpoint is implemented and verified.
