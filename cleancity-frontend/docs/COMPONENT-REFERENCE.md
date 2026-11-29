# CleanCity source reference

This inventory describes the current files, not the aspirational architecture. Exports are extracted from source; browser behavior is unverified.

| File | Responsibility | Named exports |
|---|---|---|
| `src/App.jsx` | Session validation, navigation, supported API screen routing and legacy demo routes. | App |
| `src/api/authApi.js` | Backend session, registration, profile and password adapters. | login, currentUser, logout, registerCitizen, registerWorker, updateProfile, changePassword |
| `src/api/axiosClient.js` | Credentialed Axios client, CSRF token bootstrap and API errors. | clearCsrfToken |
| `src/api/backend.js` | Re-exports only implemented backend adapters. | — |
| `src/api/accountApi.js` | Directory, address and capacity API adapters. | directoryApi, addressApi, capacityApi |
| `src/api/staffApi.js` | Worker application, dispatch and administrator API adapters. | applicationApi, dispatchApi, adminUsersApi |
| `src/api/complaintApi.js` | Local-only complaint demo adapter; no backend complaint endpoint exists. | complaintApi |
| `src/api/contracts.mjs` | Historical proposed route helpers; not used by application screens. | createContracts |
| `src/api/demoAccounts.mjs` | Mock registration, approval and administrator credentials. | accounts, register, verify, reset, applications, decide, localLogin, resubmit, provisionAdmin |
| `src/api/mock.js` | Seed, legacy migration, synchronous localStorage mutations and history recording for unsupported demo features. | read, write |
| `src/api/pickupApi.js` | Backend pickup list/create/detail/cancel/reschedule and availability. | pickupApi |
| `src/components/common/Records.jsx` | Record filtering, pagination and detail/timeline views. | RecordList, Timeline, RecordDetails |
| `src/components/map/DeviceTracking.jsx` | Device GPS preview. | DeviceTracking |
| `src/components/map/FleetMap.jsx` | Fleet simulation and operational map. | FleetMap |
| `src/components/map/MapView.jsx` | Map display; demo tracking, not server telemetry. | MapView |
| `src/components/map/fleet.mjs` | Distance, nearest-neighbor and hotspot helpers. | distance, optimize, hotspots, nearest |
| `src/components/map/map.css` | Map-specific presentation. | — |
| `src/components/map/routing.mjs` | OSRM route parsing and interpolation. | parseRoute, positionAt, fetchRoadRoute |
| `src/components/media/Evidence.jsx` | File selection and stored image galleries. | EvidencePicker, EvidenceGallery |
| `src/components/media/storage.mjs` | Image validation, compression and IndexedDB storage. | validateImage, getImage, removeImage, saveImage, saveImages |
| `src/features/AccountSystem.jsx` | Resubmission and shared system screens. | Resubmit, SystemScreen |
| `src/features/authFlow.jsx` | Backend citizen/worker registration and verification resend; password reset unavailable. | AuthFlow |
| `src/features/citizen/Workflows.jsx` | Citizen actions, community issues, center directory and preferences. | CitizenActions, CommunityIssues, CenterDirectory, Preferences |
| `src/features/citizen/workflows.mjs` | Citizen ownership, rescheduling, ratings and complaint actions. | owned, reschedule, rate, complaintAction, upvote, centerReview |
| `src/features/enhancements/Reliability.jsx` | Connection status and render error recovery. | ConnectionStatus, ErrorBoundary |
| `src/features/enhancements/Tools.jsx` | Calendar, charts, badges, search, tour, accessibility and skeleton. | Calendar, Charts, Badges, Search, Tour, Accessibility, Skeleton |
| `src/features/operations/Advanced.jsx` | SLA, reassignment and holiday operations. | Advanced |
| `src/features/operations/Approvals.jsx` | Applicant review UI. | Approvals |
| `src/features/operations/Collection.jsx` | Legacy local-demo collection wizard. Active workers use the backend collection workflow in `src/features/backend/WorkerCollectionForm.jsx`. | TaskDetail |
| `src/features/operations/Workspace.jsx` | Remaining role-specific demo forms/lists; labels local-only workflows. | menus, Workspace |
| `src/features/operations/collection.mjs` | Ward slot configuration and vehicle allocation. | scheduleKey, slots, wardSlots, configureSlots, allocateVehicle, workerVehicle |
| `src/features/operations/dispatch.mjs` | Workload-based assignment and maintenance. | dispatch, maintenance, performance |
| `src/features/operations/history.mjs` | Record committed status and assignment changes. | recordChanges |
| `src/features/operations/model.mjs` | Pickup state machine and scoped visibility. | adminRoles, visible, transition |
| `src/features/operations/municipality.mjs` | Municipality, ward and worker shift scoping. | cityId, wardId, sameCity, sameWard, municipalRows, scopeFields, demoCities, shiftKey, onShift, toggleShift |
| `src/features/operations/platform.mjs` | Center ownership, city/ward onboarding, moderation and flags. | operatorCenter, centerAction, centerRows, onboardCity, auditRows, addWard, assignCenter, moderateReview, rewardPoints, setRewardPoints, setFlag |
| `src/features/operations/policies.mjs` | Booking capacity, SLA and reassignment rules. | validateBooking, slaState, proposeReassignment |
| `src/features/profile/Profile.jsx` | Profile and address forms. | Profile |
| `src/features/profile/accounts.mjs` | Account-specific profile and address mutations. | ownerOf, addressesFor, saveAddress, removeAddress, saveProfile, editAddress |
| `src/features/rewards/Rewards.jsx` | Reward and administration views. | Rewards |
| `src/features/rewards/ledger.mjs` | Reward lots, balance, expiry, redemption and fraud review. | demo, initRewards, lots, balance, tier, earn, redeem, review |
| `src/hooks/useDeviceLocation.js` | Browser geolocation hook. | useDeviceLocation |
| `src/main.jsx` | React mount, error boundary and production service worker. | — |
| `src/routes/detail.mjs` | Hash route parsing and construction. | parseRoute, routeHash |
| `src/store/authStore.js` | Persisted Zustand identity and session. | useAuth |
| `src/store/session.mjs` | Demo session expiry rules. | SESSION_MS, expired |
| `src/style.css` | Global visual system and responsive rules. | — |
