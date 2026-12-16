# TruthLens System Architecture

## Components and request flow

```mermaid
flowchart LR
  U[User browser] -->|HTTPS / React SPA| FE[React + TypeScript + Tailwind]
  FE -->|JWT + JSON REST| API[Spring Boot 3 API]
  API -->|JPA / Hibernate| DB[(MySQL 8)]
  API -->|X-Internal-Token / JSON| ML[Private Flask inference service]
  ML -->|Loaded TF-IDF + classifier| MODEL[(Versioned model artifacts)]
  API -->|Flyway schema migrations| DB
```

1. React validates form shape and posts text to the authenticated Spring API.
2. Spring validates length and ownership context, applies rate limits, and calls Flask over a private service network with an internal shared secret.
3. Flask cleans/vectorizes the text and loads the trained classifier once at process startup; it never trains during requests.
4. Spring stores the prediction, model version, confidence, timestamp, user ID, and submitted text in MySQL.
5. React displays the prediction and limitations; subsequent requests read the saved record through owner-scoped endpoints.

## Trust boundaries and security

- Browser is untrusted. It receives only a short-lived access JWT in memory and a CSRF token; refresh token is HttpOnly. Password hashes and all secrets remain server-side.
- Spring is the public application API and validates all inputs. All database access uses parameterized JPA queries and constrained repositories.
- Flask has no public ingress. Calls require constant-time comparison of the internal token. Only Spring should be authorized to reach it.
- MySQL is private. Credentials and signing keys come from environment variables or production secret management.
- Production terminates HTTPS at a trusted ingress and keeps backend, ML, and database private. Configure exact CORS origins, secure cookies, edge rate limits, centralized redacted logging, backups, and health probes.

## Repository layout

```text
frontend/       React application, reusable components, pages, API services, tests
backend/        Spring Boot controllers, DTOs, services, entities, repositories, migrations
ml-service/     Flask routes, preprocessing, offline training, inference tests, local artifacts
docs/           API, ML methodology, deployment, architecture and testing guidance
outputs/        Database design and actual model evaluation report
docker-compose.yml
docker-compose.production.yml
```

## Main data flow diagram

```mermaid
sequenceDiagram
  actor User
  participant Browser as React browser
  participant Java as Spring Boot
  participant Py as Flask ML
  participant SQL as MySQL
  User->>Browser: Submit article text
  Browser->>Java: POST /api/v1/predictions (access JWT)
  Java->>Java: Validate size, auth, rate limit
  Java->>Py: POST /internal/v1/predict (internal token)
  Py->>Py: Preprocess, TF-IDF transform, predict
  Py-->>Java: REAL/FAKE, raw score, model version
  Java->>SQL: Persist owner-scoped history
  SQL-->>Java: Saved record ID and timestamp
  Java-->>Browser: Prediction response
  Browser-->>User: Result with score caveat and follow-up options
```

## Development phases

1. Approved requirements and architecture.
2. Normalized schema and Flyway migrations.
3. Modular repositories and environment configuration.
4. Dataset preparation and reproducible model evaluation.
5. Private Flask inference service.
6. Spring APIs, persistence, orchestration and reporting.
7. Authentication, authorization, validation and security controls.
8. Responsive React pages from the supplied visual reference.
9. React/Spring/Flask/MySQL integration.
10. Unit, component, API, database, model, and end-to-end tests.
11. Container images and Compose configurations.
12. Provider-specific deployment after secrets, DNS, TLS, database, and resource plans are configured.
13. Final operating documentation and presentation material.
