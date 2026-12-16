# TruthLens

TruthLens is a coursework full-stack news text classification application built with React/TypeScript, Spring Boot, Flask, and MySQL. It returns an ML model's REAL/FAKE text classification and raw model score; it does not verify facts.

## Project status

- Phase 1: requirements and architecture approved.
- Phase 2: normalized MySQL schema and Flyway migrations V1-V6 implemented.
- Phase 3: modular project structure and environment templates established.
- Phase 4: dataset prepared; Logistic Regression and Random Forest compared; selected model evaluated on held-out data. See [evaluation report](outputs/model-evaluation-report.md).
- Phase 5: Flask inference API and readiness endpoint implemented with internal token authentication.
- Phase 6: Spring REST APIs, JPA persistence, owner-scoped history, admin reporting, and Flyway implemented.
- Phase 7: BCrypt, JWT access tokens, rotating HttpOnly refresh cookies, CSRF protection, RBAC, and rate limiting implemented.
- Phase 8: reference-inspired responsive React/TypeScript/Tailwind application implemented with public, account, analysis, history, and admin pages.
- Phase 9: frontend-to-Spring-to-Flask-to-MySQL prediction path integrated and exercised locally.
- Phase 10: Python, Java, and frontend tests executed; results below.
- Phase 11: Dockerfiles and Compose development/production templates prepared. Docker image/Compose runtime was not executed because Docker Desktop daemon was unavailable in the local environment.
- Phases 12-13: cloud deployment and final presentation materials remain deployment-specific follow-up work.

## Test record

- Python ML service: `9 passed`.
- Spring Boot: Maven test suite passed; includes service/auth unit tests. Local MySQL-backed end-to-end API flow also passed registration, login, RBAC, actual Flask inference, history, dashboard, refresh rotation, owner deletion, admin metrics, and logout.
- Frontend: Vitest component tests passed; production TypeScript/Vite build passed.
- The Vite build uses route-level code splitting. Run the commands below to reproduce against your current environment.

## Technology and structure

- `frontend/`: React, TypeScript, Tailwind CSS, Axios, React Router, Recharts.
- `backend/`: Java 17, Spring Boot 3, Spring Security, JPA/Hibernate, Flyway, Maven.
- `ml-service/`: Flask, scikit-learn, Pandas, NumPy, NLTK, offline training workflow.
- `docs/`: API, ML methodology, deployment guide, and architecture documentation.
- `outputs/`: database design and model evaluation report.

## Local setup

To use MySQL Server installed on the Windows host instead of the Compose database, follow [local MySQL setup](docs/local-mysql-setup.md). The local launcher points Spring Boot at `127.0.0.1:3306`; Flyway creates the tables at backend startup.

Copy `.env.example` to `.env`, replace every placeholder privately, and prepare model artifacts before running Compose:

```powershell
cd ml-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m training.download_dataset
python -m training.train --data data/raw/RealFakeNews.csv --output artifacts --dataset-id fauxNeuz/RealFakeNews --revision 8deba33 --license CC-BY-NC-SA-4.0 --accessed-on 2026-12-16
cd ..
docker compose up --build
```

Open `http://localhost:8088`. Compose starts MySQL, the private Flask service, Spring Boot, and Nginx-hosted React. For frontend hot reload, use `npm ci` then `npm run dev` in `frontend/`, set `VITE_API_BASE_URL=http://localhost:8080/api/v1`, and set `FRONTEND_ORIGIN=http://localhost:5173` for the backend. See [deployment guide](docs/deployment.md) for full environment and operational details.

## Commands

```powershell
cd frontend; npm ci; npm run test; npm run build
cd ../backend; mvn test
cd ../ml-service; pytest
```

The end-to-end API contract and security notes are in [API documentation](docs/api.md); schemas and relationships are in [database design](outputs/database-design.md).

## Data, privacy, and limitations

The selected `fauxNeuz/RealFakeNews` dataset is CC BY-NC-SA 4.0 for academic/non-commercial use. The corpus and training artifacts are excluded from Git; review the dataset card and license before reuse or redistribution. Evaluation results are from an executed, random held-out split and do not establish real-world performance on current news. The score is not calibrated certainty. User-submitted article text is stored in the account's prediction history until the user deletes the record. Never commit `.env` files or production secrets.
