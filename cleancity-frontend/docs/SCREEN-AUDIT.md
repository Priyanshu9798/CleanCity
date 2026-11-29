# CleanCity — 68-screen static requirements audit

Basis: original Pasted text(20261129-052215).txt, final screen count and sections A/C/W/D/O/S. The original count is approximate; combined flows are split below to match its final 68 target. This is a static source audit, not browser acceptance. P = partial implementation, M = missing dedicated functional view, B = basic implementation present (not fully verified). Backend-dependent requirements are not considered delivered.

| ID | Screen | State | Source / remaining gap |
|---|---|---|---|
| A1 | Landing | B | App; sample statistics need labeling |
| A2 | Register | P | authFlow; full role documents and contact fields |
| A3 | Login | B | App; local credentials only |
| A4 | Forgot/reset | P | authFlow; mock code only |
| A5 | Verify email | P | authFlow inline stage; resend/token flow |
| A6 | Waste guide | P | App; search and detailed guidance |
| A7 | Public centers map | P | MapView; directory filters and coordinates |
| A8 | Center detail | M | No detail route |
| C1 | Citizen dashboard | P | App; full upcoming collection and metrics |
| C2 | Pickup wizard | P | App; optional evidence, urgency, full slot UI |
| C3 | Pickup success | P | Tracking redirect; no dedicated confirmation |
| C4 | My requests | B | App/RecordList; basic filters |
| C5 | Request detail | P | RecordDetails; reschedule/rating missing |
| C6 | Live tracking | P | MapView; simulated Bhopal route only |
| C7 | Complaint form | P | App; nearby duplicate/upvote workflow missing |
| C8 | My complaints | B | App/RecordList; basic list |
| C9 | Complaint detail | P | history/evidence; reopen/remind/rating missing |
| C10 | Schedule | P | Calendar; area schedule/holiday overlay |
| C11 | Centers | P | shared map; filters and reviews |
| C12 | Rewards | P | Rewards; full tiers and scope rules |
| C13 | Notifications | P | App; category filters/preferences/reminders |
| C14 | Profile | P | Profile; password/photo/delete account |
| C15 | Addresses | P | Profile; default address and geo fields |
| W1 | Today's tasks | P | Workspace; date-specific task prioritization |
| W2 | Route map | P | FleetMap; demo geometry only |
| W3 | Task detail | P | expandable RecordDetails; dedicated route missing |
| W4 | Collection flow | P | Workspace; inline evidence form, not wizard |
| W5 | Complaints assigned | P | Workspace; comments/escalation missing |
| W6 | Shift and vehicle | P | account-specific shift; vehicle assignment still fixed |
| W7 | History/performance | P | Workspace/Charts; performance filters |
| W8 | Notifications | P | shared App; worker event delivery |
| W9 | Profile | P | shared Profile; worker-specific fields |
| D1 | Overview | P | Workspace; attention queue and KPI coverage |
| D2 | Approvals | P | Approvals; full verification documents |
| D3 | Pickup requests | P | Workspace; reschedule/urgent/cancel/auto-assign |
| D4 | Complaints list/map | P | Workspace/FleetMap; severity filters and merge |
| D5 | Complaint detail | P | inline details; dedicated admin route/actions |
| D6 | Workers | P | Workspace; edit/performance/verification |
| D7 | Leave/reassignment | P | Workspace/Advanced; full conflict handling |
| D8 | Vehicles | P | Workspace; maintenance and vehicle details |
| D9 | Area schedule | P | Slot capacity; editable weekly schedule missing |
| D10 | Daily assignments | P | Workspace; vehicle/route publishing |
| D11 | Auto-assignment settings | M | No dedicated settings controls |
| D12 | Holidays | P | Advanced; impact preview/rescheduling |
| D13 | Recycling management | P | Workspace; verification/moderation |
| D14 | Rewards config | P | Rewards; municipality isolation |
| D15 | Citizens management | P | Workspace; account detail/points/status |
| D16 | Analytics | P | Charts; complete date/ward filters |
| D17 | Live map/heatmap | P | FleetMap; synthetic fleet, Indore missing |
| D18 | Announcements | P | Workspace; targeting/send workflow |
| D19 | Audit logs | P | Workspace; tenant scope and filters |
| D20 | Settings | P | Workspace; grouped settings and categories |
| D21 | Wards/municipality | P | Workspace; ward officer and boundary management |
| D22 | Admin profile | P | shared Profile; password and preferences |
| O1 | Registration/status | P | authFlow/Resubmit; full center details and status |
| O2 | My center | P | Workspace; operator ownership and re-verification |
| O3 | Incoming materials | P | Workspace; date/source/filter and ownership |
| O4 | Reviews | P | Workspace; reply/report and ownership |
| S1 | Municipalities | P | Workspace; onboarding defaults/suspension enforcement |
| S2 | Admin accounts | P | Workspace; invite/reset/impersonation |
| S3 | Global settings | P | Workspace; templates and flags |
| S4 | Platform stats | P | Dashboard/Charts; city comparison and real metrics |
| S5 | Health/audit | P | Workspace; local placeholder and audit list |
| X1 | 404 | P | App; unknown route while signed out shows login |
| X2 | 403 | P | App; client-only guard |
| X3 | Session expired | B | AccountSystem; local 8h session |
| X4 | Maintenance | P | AccountSystem; preview only |
| X5 | Error boundary | B | Reliability; render recovery only |

## Critical defects and sequencing
1. Fixed in this revision: worker shift state was global. Now keyed by municipality and worker email; old global shift is deliberately ignored, workers must start again. Two regression tests added.
2. P0: tenant-scope reward settings, operator center/material/review records, audit logs; ensure all mock mutations validate scope. Client-side storage cannot provide real authorization.
3. P0: build and browser smoke test all roles. npm test passes 34 tests; npm run build fails because Vite is not installed. No browser acceptance performed.
4. P1: center detail and auto-assignment settings; complete pickup/complaint actions, operator ownership, schedule and profile workflows.
5. P1: replace hard-coded Bhopal maps for other municipalities; real live tracking requires backend.
6. P2: complete API adapters and component documentation. Existing HTTP adapters cover only part of original endpoint list; mock mode is the supported demo.
