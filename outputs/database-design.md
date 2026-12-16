# TruthLens Database Design

**Phase:** 2 — Database design  
**Status:** Approved architecture, detailed schema proposal for review  
**Database:** MySQL 8 (InnoDB, `utf8mb4`)  
**Persistence:** Spring Data JPA / Hibernate  
**Schema changes:** Flyway

## 1. Scope and design decisions

MySQL is the system of record for application accounts, authorization assignments, user prediction history, refresh-token revocation state, and published model evaluation metadata. The browser and Python inference service do not connect directly to the database; Spring Boot is the sole application data access layer.

Design choices:

- Use numeric `BIGINT` primary keys and InnoDB foreign keys.
- Store timestamps as UTC `DATETIME(6)`; configure JVM, JDBC and database sessions consistently for UTC.
- Store email addresses normalized to lowercase by the application and use a case-insensitive unique collation as a second safeguard.
- Represent roles through a many-to-many join table so that future roles do not require a schema redesign.
- Store each submitted article with its prediction so that authorized users can view their history. This means article text is sensitive user content. Retention duration and user deletion behavior must be documented before production; this design does not silently discard records.
- Store confidence as a decimal from 0 to 1. The API may convert it to a percentage for display.
- Store model evaluation metrics as JSON for flexible reporting, while keeping model identity, algorithm and dataset provenance in queryable columns.
- Do not persist passwords, raw refresh tokens, JWT access tokens, or secrets in these tables.

## 2. Entity relationships

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : assigned
    ROLES ||--o{ USER_ROLES : grants
    USERS ||--o{ PREDICTION_HISTORY : creates
    USERS ||--o{ REFRESH_TOKENS : owns

    USERS {
      BIGINT id PK
      VARCHAR full_name
      VARCHAR email UK
      VARCHAR password_hash
      BOOLEAN enabled
      DATETIME created_at
      DATETIME updated_at
    }
    ROLES {
      BIGINT id PK
      VARCHAR name UK
    }
    USER_ROLES {
      BIGINT user_id PK,FK
      BIGINT role_id PK,FK
      DATETIME assigned_at
    }
    PREDICTION_HISTORY {
      BIGINT id PK
      BIGINT user_id FK
      MEDIUMTEXT submitted_text
      CHAR text_hash
      VARCHAR label
      DECIMAL confidence
      VARCHAR model_version
      DATETIME created_at
    }
    REFRESH_TOKENS {
      BIGINT id PK
      BIGINT user_id FK
      CHAR token_hash UK
      CHAR family_id
      DATETIME expires_at
      DATETIME revoked_at
      DATETIME created_at
    }
    MODEL_METRICS {
      BIGINT id PK
      VARCHAR model_version UK
      VARCHAR algorithm
      VARCHAR vectorizer
      JSON evaluation_metrics
      VARCHAR dataset_reference
      DATETIME evaluated_at
    }
```

## 3. Table specification

### `users`

| Column | Type | Rules / purpose |
|---|---|---|
| `id` | `BIGINT` | Primary key, auto increment |
| `full_name` | `VARCHAR(120)` | Required; trimmed and validated by API |
| `email` | `VARCHAR(254)` | Required, unique; normalized lowercase |
| `password_hash` | `VARCHAR(100)` | Required BCrypt hash only |
| `enabled` | `BOOLEAN` | Required; defaults true; admin can disable |
| `created_at` | `DATETIME(6)` | Required, UTC |
| `updated_at` | `DATETIME(6)` | Required, updated by persistence layer |

### `roles`

| Column | Type | Rules / purpose |
|---|---|---|
| `id` | `BIGINT` | Primary key, auto increment |
| `name` | `VARCHAR(40)` | Required, unique; seeded values `USER`, `ADMIN` |

### `user_roles`

| Column | Type | Rules / purpose |
|---|---|---|
| `user_id` | `BIGINT` | FK to `users.id`, part of composite primary key |
| `role_id` | `BIGINT` | FK to `roles.id`, part of composite primary key |
| `assigned_at` | `DATETIME(6)` | Required, UTC |

The composite key prevents duplicate assignment. Removing a user removes their role assignments (`ON DELETE CASCADE`); role deletion should be restricted while assignments exist. Only a controlled admin workflow or database bootstrap process may grant `ADMIN`.

### `prediction_history`

| Column | Type | Rules / purpose |
|---|---|---|
| `id` | `BIGINT` | Primary key, auto increment |
| `user_id` | `BIGINT` | Required FK to `users.id` |
| `submitted_text` | `MEDIUMTEXT` | Required original text for history display; enforce API length limit |
| `text_hash` | `CHAR(64)` | Required SHA-256 hex digest for deduplication/diagnostics; not a substitute for the text |
| `label` | `VARCHAR(8)` | Required; check constraint restricts to `REAL` or `FAKE` |
| `confidence` | `DECIMAL(5,4)` | Required; check constraint 0 through 1 inclusive |
| `model_version` | `VARCHAR(80)` | Required version identifier returned by the ML service |
| `created_at` | `DATETIME(6)` | Required, UTC prediction timestamp |

`user_id` is indexed with `created_at` and with `label, created_at` for recent-history and filter queries. Deleting a prediction must be scoped to its owner in the service/repository query. User deletion cascades to their predictions.

### `refresh_tokens`

| Column | Type | Rules / purpose |
|---|---|---|
| `id` | `BIGINT` | Primary key, auto increment |
| `user_id` | `BIGINT` | Required FK to `users.id` |
| `token_hash` | `CHAR(64)` | Required unique digest; never store raw token |
| `family_id` | `CHAR(36)` | Required session/rotation family identifier |
| `expires_at` | `DATETIME(6)` | Required expiry timestamp |
| `revoked_at` | `DATETIME(6)` | Nullable; set when logged out, rotated or invalidated |
| `created_at` | `DATETIME(6)` | Required issue timestamp |

Index `(user_id, expires_at)` for session management and cleanup. Reuse of a revoked refresh token should revoke the token family. User deletion cascades to refresh-token records.

### `model_metrics`

| Column | Type | Rules / purpose |
|---|---|---|
| `id` | `BIGINT` | Primary key, auto increment |
| `model_version` | `VARCHAR(80)` | Required unique artifact/evaluation version |
| `algorithm` | `VARCHAR(80)` | Required, e.g. Logistic Regression or Random Forest |
| `vectorizer` | `VARCHAR(80)` | Required, e.g. TF-IDF configuration identifier |
| `evaluation_metrics` | `JSON` | Required metrics, split metadata and confusion matrix |
| `dataset_reference` | `VARCHAR(500)` | Required source/version/license reference, no dataset secrets |
| `evaluated_at` | `DATETIME(6)` | Required evaluation timestamp |

Metrics become visible in the admin UI only after a real evaluation artifact has been reviewed and recorded. Model metrics are not prediction history and are not inferred from recent user submissions.

## 4. Constraints and indexes

- Unique: `users.email`, `roles.name`, `refresh_tokens.token_hash`, `model_metrics.model_version`.
- Foreign keys: all relationships listed above; use InnoDB and explicit delete behavior.
- Checks: prediction label in (`REAL`, `FAKE`); confidence between 0 and 1. MySQL 8.0.16+ enforces check constraints, so use a supported MySQL 8 release.
- Indexes: `prediction_history(user_id, created_at)`, `refresh_tokens(user_id, expires_at)`, and any role lookup key required by authentication.
- Pagination: history queries use stable ordering by `created_at DESC, id DESC` to avoid ambiguity when timestamps match.
- Input limits: application layer enforces configured text length before persistence and ML invocation; database column capacity is not the request limit.
- Use bound parameters/JPA methods; never construct SQL from user-provided search terms.

## 5. Flyway migration plan

Use immutable, ordered migrations in `backend/src/main/resources/db/migration/`:

1. `V1__create_users_and_roles.sql` — users and roles tables, unique indexes, initial `USER` and `ADMIN` role rows.
2. `V2__create_user_roles.sql` — role assignment join table and foreign keys.
3. `V3__create_prediction_history.sql` — history table, label/confidence checks, ownership/time indexes.
4. `V4__create_refresh_tokens.sql` — hashed refresh token records and expiry indexes.
5. `V5__create_model_metrics.sql` — versioned evaluation metadata table.
6. `V6__record_truthlens_v1_model_metrics.sql` — the actual evaluated model run recorded in the evaluation report.

Run Flyway before Hibernate validation at startup. Configure Hibernate with schema validation (`ddl-auto=validate`), not automatic schema creation/update. Never edit a migration already applied in a shared environment; add a new migration for later changes. Test migrations from an empty database and from the prior released schema before deployment.

## 6. Data lifecycle and privacy decisions

The submitted article can contain personal or sensitive information. Before production, decide and document:

1. Whether full article text is retained, and for how long.
2. Whether deleting an account permanently deletes its prediction history or invokes a defined anonymization process.
3. Whether administrator access to user content is necessary. Default admin dashboards should aggregate counts and avoid exposing full text unless an explicit support requirement exists.
4. Whether content may be used for model improvement. The default should be no training reuse without a separately defined consent and governance process.

The application should avoid logging full article text, passwords, JWTs or refresh tokens. A `text_hash` can support integrity checks and duplicate analysis, but is not anonymization because source text may be guessable.

## 7. Decisions recorded for the first migration

- Maximum prediction text is 5,000 characters, matching the approved reference design; minimum is 20 characters. Store one submitted text field.
- Retain prediction text until the owning user deletes it; deleting the account cascades to its history.
- Registration grants only `USER`. Provision administrators through a controlled, documented bootstrap process.
- Model version follows the training artifact metadata; evaluation metrics use a JSON object and are recorded only after actual evaluation.

The first evaluation is inserted by V6 so the admin metrics view starts with the measured model run. Later model versions should add a new reviewed migration or a controlled metrics-import process; do not edit V6 after it has run.

