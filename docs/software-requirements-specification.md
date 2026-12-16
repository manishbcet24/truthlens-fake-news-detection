# Software Requirements Specification

## Purpose and scope

TruthLens is an academic web application that lets registered users submit English news text to a machine learning classifier and review prior analyses. It returns a predicted class and raw class score. It does not fact-check, authenticate sources, or guarantee accuracy.

## Actors

- Visitor: views landing/about pages and registers or signs in.
- User: manages profile, analyzes text, reviews/filters/deletes own history, and views personal statistics.
- Administrator: views aggregate system activity, accounts, model evaluation metrics, and can enable/disable accounts.
- ML service: private service called by Spring Boot for inference only.

## Functional requirements

1. Registration validates name, email, and password and assigns the USER role.
2. Authentication uses BCrypt password hashes, short-lived signed access JWTs, rotating HttpOnly refresh cookies, and CSRF protection.
3. Authenticated users may submit 20-5,000 characters. Server-side validation is authoritative.
4. Spring invokes a separately deployed Flask service using internal authentication. Flask loads saved model artifacts and never trains per request.
5. A successful prediction stores user, submitted text, predicted label, raw confidence score, model version, and timestamps.
6. Users may page, search, filter by label, read, and delete only their own prediction records.
7. Personal dashboard counts and charts are based on stored user data; empty accounts show an empty state.
8. Users may update name/email and change their password; password changes revoke existing refresh sessions.
9. Admin APIs require ADMIN role, support user status management, system counts, activity, trends, and saved model metrics.
10. The responsive application provides landing, login, registration, user dashboard, detect/result, history, profile, admin dashboard/users/analyses/model metrics, and about pages.

## Non-functional and security requirements

- Frontend: React, TypeScript, Tailwind CSS, Axios, React Router.
- API: Java 17, Spring Boot 3, Spring Security, JPA, Flyway, REST.
- ML: Python/Flask, NLTK preprocessing, TF-IDF, Logistic Regression and Random Forest evaluation, saved inference artifact.
- Persistence: MySQL 8 with foreign keys, constraints, indexes, normalized user/role/prediction/model-metric data, and UTC timestamps.
- Validate at API boundaries; use parameterized ORM queries, safe errors, exact-origin CORS, request limits, secrets in environment/secret stores, role checks, and ownership predicates.
- Serve over HTTPS in production. Keep ML and database off public ingress. Redact submitted text and credentials from logs.
- Provide liveness/readiness checks, centralized logs, migrations, backup/restore procedures, and configurable service URLs.
- Support mobile, tablet, laptop, and desktop widths.

## Data and constraints

The training dataset is licensed CC BY-NC-SA 4.0 and is limited to the approved academic/non-commercial scope. Evaluation results must be from executed runs and labeled with dataset revision/split. The model's raw predict_proba output is not calibrated certainty and must not be represented as truth verification.

## Acceptance criteria

- Public account creation and authentication work without exposing secrets to the browser.
- Prediction requests follow React -> Spring -> authenticated Flask -> MySQL and return the saved record.
- A user cannot view or delete another user's history; non-admins cannot use admin routes.
- Admin and user dashboards show actual database values and graceful empty/error/loading states.
- Schema changes are Flyway-managed; Docker images consume environment-based configuration.
- Unit/component tests, service tests, database-backed integration, ML evaluation, and the full request flow are executed and recorded with truthful outcomes.
