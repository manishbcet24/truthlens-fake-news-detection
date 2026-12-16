# Testing and Verification

## Automated test layers

- Frontend: Vitest and Testing Library exercise public page content and an analysis form submission/navigation path. Run `cd frontend; npm ci; npm run test`.
- Backend: JUnit 5 and Mockito cover authentication and prediction services. Run `cd backend; mvn test`.
- ML service: pytest covers API validation/authentication, preprocessing, model loading, and inference behavior. Run `cd ml-service; pytest`.
- Integration: run MySQL 8, Flask, and Spring with isolated test credentials. Verify migrations, account creation/login, role access, real inference, persisted history, refresh rotation, owner-scoped deletion, admin reporting, and logout.
- Browser checks: inspect public/authenticated page rendering at desktop/mobile widths, form constraints, API errors, loading states, navigation, and keyboard labels.

## Recorded results for this workspace

- Python ML: 9 tests passed in the recorded run.
- Java: 4 JUnit tests passed with Maven. An isolated MySQL-backed full API flow passed readiness, registration, login, profile, RBAC, actual Flask inference, MySQL history/dashboard, refresh rotation, owner deletion, admin metrics, and logout.
- Frontend: 3 Vitest component tests passed; `npm run build` passed with route-level code splitting. The UI was visually inspected in the local browser for landing and login pages.
- Docker images/runtime were not built or run because Docker Desktop could not start its daemon in this environment. Compose templates still require validation on a Docker-enabled machine.

Re-run these commands before a release; results above describe only the recorded environment and code state. Do not infer cloud or load-test readiness from local tests.

## Manual/API smoke checklist

1. Confirm `/health/live` and `/health/ready`; readiness must fail when MySQL or Flask is unavailable.
2. Register and log in; verify refresh cookies are HttpOnly and CSRF is checked on refresh/logout.
3. Request a prediction with 19 chars and 5,001 chars; expect validation errors. Submit a valid article and verify a real model version, bounded score, and stored history.
4. Create two users and confirm one cannot read/delete the other's prediction.
5. Confirm USER receives 403 on admin endpoints; ADMIN can read metrics/users and change a target user's enabled status.
6. Verify MySQL migrations are applied from Flyway and application SQL data persists across restart.
7. Verify frontend API origin, CORS, HTTPS, secure cookies, backups, log redaction, and container readiness in the target environment.
