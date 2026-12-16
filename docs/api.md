# TruthLens REST API

Base path: `/api/v1`. Successful responses are JSON unless the endpoint returns `204`/empty. Errors use `{ "code", "message", "timestamp" }` and do not expose stack traces.

## Authentication

Access tokens are signed HS256 JWTs with a 15-minute default lifetime. Send them as `Authorization: Bearer <accessToken>`. Refresh tokens are rotated, stored as SHA-256 hashes in MySQL, and sent only in an HttpOnly `truthlens_refresh` cookie. The frontend keeps access tokens in memory.

`GET /auth/csrf` returns a per-session CSRF token and sets the matching `truthlens_csrf` cookie. Send the returned token in `X-CSRF-Token` for `/auth/refresh` and `/auth/logout`. Login and refresh responses include the next CSRF token. CORS allows only the configured frontend origin and credentials.

## Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/auth/csrf` | Public | Issue CSRF token/cookie for refresh and logout |
| POST | `/auth/register` | Public | Create account; registration assigns `USER` only |
| POST | `/auth/login` | Public | Authenticate and issue access token plus refresh cookie |
| POST | `/auth/refresh` | Refresh cookie + CSRF | Rotate refresh cookie and return a new access token |
| POST | `/auth/logout` | Refresh cookie + CSRF when signed in | Revoke refresh token and clear cookies |
| GET | `/users/me` | Authenticated | Read profile |
| PATCH | `/users/me` | Authenticated | Update name and email |
| POST | `/users/me/password` | Authenticated | Change password and revoke refresh sessions |
| POST | `/predictions` | Authenticated | Validate text, call Flask, store and return prediction |
| GET | `/predictions` | Authenticated | Own history with `q`, `label`, `page`, `size` filters |
| GET | `/predictions/{id}` | Owner | Read a safely truncated prediction result |
| DELETE | `/predictions/{id}` | Owner | Delete own history record |
| GET | `/dashboard/summary` | Authenticated | Own prediction counts, recent activity and evaluated model accuracy |
| GET | `/admin/summary` | Admin | User/prediction totals and label distribution |
| GET | `/admin/users` | Admin | Searchable, paginated user list |
| PATCH | `/admin/users/{id}/status` | Admin | Enable/disable a user; admins cannot disable their own account |
| GET | `/admin/analyses` | Admin | Prediction activity metadata without submitted text |
| GET | `/admin/trends?days=7` | Admin | Daily REAL/FAKE analysis counts for the last 1–90 days |
| GET | `/admin/model-metrics` | Admin | Recorded evaluation results and dataset reference |

## Prediction contract

`POST /predictions` accepts `{ "text": "..." }`; trimmed text must contain 20–5,000 characters. A successful response contains a database ID, `label` (`REAL` or `FAKE`), `confidence` in `[0,1]`, model version, safe preview and UTC timestamp. Confidence is the classifier's raw `predict_proba` value and is not calibrated certainty. The service returns `503` when Flask/model inference is unavailable and does not store a dummy result.

History results include previews rather than full article text. `q` searches only the authenticated user's records; `label` accepts `REAL` or `FAKE`; page size is limited to 50. Deletion and detail retrieval always include the user ID in the data query.

## Operational endpoints

- `GET /health/live` reports process liveness.
- `GET /health/ready` checks MySQL and the Flask model readiness endpoint; it returns `503` if either dependency is unavailable.
- Spring Actuator exposes health/info only. The Flask service exposes `/health/live`, `/health/ready`, and a private `/internal/v1/predict` endpoint authenticated with `X-Internal-Token`.

Public login/register/refresh requests are limited to 10 requests/minute/IP and prediction requests to 20/minute/IP per backend instance. Production ingress should also enforce shared rate limits across replicas.
