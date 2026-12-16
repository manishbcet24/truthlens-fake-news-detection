# TruthLens Deployment Guide

## Before building containers

The training CSV and binary model artifacts are excluded from Git. The academic dataset is CC BY-NC-SA 4.0, so this configuration is intended for non-commercial coursework. Download and train as documented in [ML methodology](ml-methodology.md) before building the ML container:

```powershell
cd ml-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m training.download_dataset
python -m training.train --data data/raw/RealFakeNews.csv --output artifacts --dataset-id fauxNeuz/RealFakeNews --revision 8deba33 --license CC-BY-NC-SA-4.0 --accessed-on 2026-12-16
cd ..
```

The resulting `classifier.joblib`, `vectorizer.joblib`, and `metadata.json` must exist in `ml-service/artifacts/`. Keep the dataset and binary artifacts out of source control; preserve the dataset license and attribution when distributing model artifacts.

## Local development with Compose

1. Install Docker Engine/Desktop with Compose support and ensure the daemon is running.
2. Copy `.env.example` to `.env`. Set unique local MySQL, JWT, and ML service secrets. Do not commit `.env`.
3. Prepare the model as above.
4. Run `docker compose config` to validate interpolation, then `docker compose up --build`.
5. Open `http://localhost:8088`. Nginx serves the SPA and forwards `/api/` to Spring Boot. MySQL data persists in the `mysql_data` volume. Flyway applies schema migrations at backend startup.
6. Readiness checks are available through `/health/ready` and `/health/ready` behind the frontend proxy. The Flask ready check is internal at `/health/ready` on port 8000.
7. Stop with `docker compose down`. This preserves the MySQL volume. `docker compose down -v` deletes that database volume and its data.

For Vite hot reload during frontend-only work, use `npm ci` and `npm run dev` in `frontend/`, set `VITE_API_BASE_URL=http://localhost:8080/api/v1`, and set `FRONTEND_ORIGIN=http://localhost:5173` for Spring. Start MySQL, Flask, and Spring using their documented environment variables. Do not expose Flask to the public network.

## Production template

Copy `.env.production.example` to `.env.production` on the deployment host or, preferably, map every value from the platform's secret manager. Do not commit either populated file. Supply a managed MySQL 8-compatible endpoint and credentials. Provision a non-admin application account with only the required schema privileges. Configure a unique random JWT secret of at least 32 bytes and an independent ML service token. Set `SECURE_COOKIES=true`, `COOKIE_SAME_SITE=Lax`, the exact public frontend origin, and HTTPS at the ingress.

Build and run `docker compose -f docker-compose.production.yml up --build -d`. The production template intentionally has no MySQL container; the managed DB endpoint comes from `SPRING_DATASOURCE_URL`. Publish only the frontend/ingress. Keep Spring Boot and Flask private on the service network. TLS termination and HTTP-to-HTTPS redirection belong at a trusted cloud ingress or reverse proxy; forward the original scheme safely. Configure the production SPA's `/api/` and `/health/` proxy to the private backend if the platform does not run the supplied Nginx container.

Bootstrap the first administrator only through a one-time secure `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` configuration, then remove those values and restart. Do not bake secrets into images, build arguments, source control, or frontend assets.

## Resource planning and alternatives

Initial single-instance planning estimates (validate with load testing): SPA/Nginx 128-256 MiB RAM and 0.1-0.25 vCPU; Spring API 512 MiB-1 GiB RAM and 0.5-1 vCPU; Flask model inference 512 MiB-1 GiB RAM and 0.5-1 vCPU; MySQL managed tier at least 1 GiB RAM with encrypted storage, backups, and capacity based on history retention. Add headroom for JVM startup, concurrent inference, database buffers, and logging. The current Logistic Regression artifact is small, but request concurrency and database growth determine scaling more than model size.

Deploy the three containers on one VM for a small demonstration, on a managed container service with private networking, or on separate Kubernetes/cloud container workloads. Use a managed MySQL-compatible database in each case. Availability, included quotas, and prices vary by provider and can change; size resources from observed CPU, memory, latency, and database growth rather than relying on a free-tier assumption.

## Operations and release checks

- Expose liveness and readiness separately; readiness requires database and ML service checks.
- Collect container stdout/stderr centrally. Avoid logging submitted news text, passwords, cookies, JWTs, or internal service tokens. Set retention and access controls.
- Enable TLS, managed secrets, encrypted database storage, automated backups, restore drills, and alerting on readiness failures, 5xx rates, latency, and storage.
- Apply Flyway changes in a reviewed release. Back up the DB before production schema changes; test rollback/forward-fix procedures.
- Configure edge request-size limits and rate limiting in addition to the application's per-process limiter. Use a distributed limiter if scaling multiple backend replicas.
- Review the dataset license before commercial use or redistribution. The model is not a fact-checking service.
