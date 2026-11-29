# CleanCity

CleanCity is an incremental municipal waste-management application with a React
and Vite frontend and a Java 21 / Spring Boot backend.

## Project areas

- [Frontend](cleancity-frontend/README.md): React/Vite screens and connected API
  workflows.
- [Backend](cleancity-backend/README.md): API contracts, local development,
  database migrations and security notes.
- [Deployment runbook](cleancity-backend/DEPLOYMENT-RUNBOOK.md): selected
  Vercel/Render topology, cloud configuration, secret names and release gates.
- [Backend implementation plan](cleancity-backend/BACKEND-IMPLEMENTATION-PLAN.md):
  remaining implementation scope.

## Local development

1. Follow the backend README to prepare a local `.env` from `.env.example` and
   start its Docker Compose services.
2. In `cleancity-frontend`, run `npm install` and `npm run dev`.
3. Use synthetic data only. Do not commit `.env` files or put credentials in
   `VITE_*` variables.

GitHub Actions runs backend tests on Java 21 plus frontend tests and a production
build for pushes and pull requests targeting `main`.

## Status

The application is not production-ready. Some workflows remain demo-only,
Kafka/browser realtime is not implemented, cloud service connections have not
been verified, and the deployment runbook's security and acceptance gates must
pass before using real municipal data.
