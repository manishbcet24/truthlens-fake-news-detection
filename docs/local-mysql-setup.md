# Local MySQL setup

This workflow uses the MySQL Server already running on the Windows host. It does not use the MySQL container from Docker Compose.

## 1. Create a dedicated application account

In MySQL Workbench, open a SQL tab on the local server and run the following, replacing `CHOOSE_A_LONG_LOCAL_PASSWORD` with a password you choose. Keep the same password for the `.env` setup below. Do not commit or share it.

```sql
CREATE USER IF NOT EXISTS 'truthlens_app'@'127.0.0.1'
  IDENTIFIED BY 'CHOOSE_A_LONG_LOCAL_PASSWORD';
GRANT ALL PRIVILEGES ON truthlens.* TO 'truthlens_app'@'127.0.0.1';
```

The account is scoped to the dedicated `truthlens` schema. Your Workbench administrator password is not used by the application.

## 2. Configure the local environment

From the project root in PowerShell:

```powershell
Copy-Item .env.example .env
notepad .env
```

Set these entries in `.env` to match the account created above. Keep `.env` on your machine; it is ignored by Git.

```dotenv
SPRING_DATASOURCE_USERNAME=truthlens_app
SPRING_DATASOURCE_PASSWORD=your-local-password
```

Other required development settings are already represented in `.env.example`; replace development secret placeholders with local random values before using authentication. The backend launcher overrides only the datasource URL to point to `127.0.0.1:3306`.

## 3. Start the backend and apply schema migrations

From the project root:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\run-backend-local.ps1
```

Spring Boot runs Flyway migrations V1–V6 at startup. In Workbench, refresh the `truthlens` schema and confirm the application tables and `flyway_schema_history` appear. New registrations and predictions are then persisted to this local schema when the corresponding application endpoints are used.

The Flask inference service must also be running for news predictions. Database setup and user registration do not require it.

Start the local Flask service from another PowerShell terminal by running this from the project root. It loads the same `ML_SERVICE_TOKEN` from `.env` and uses the saved model artifacts:

```powershell
.\run-ml-local.ps1
```

Start the React UI from a third terminal:

```powershell
cd frontend
$env:VITE_API_BASE_URL = 'http://localhost:8080/api/v1'
npm run dev
```

Open `http://localhost:5173`, register a user, and submit an article. This exercises the React → Spring Boot → Flask → MySQL flow. Confirm the saved registration in `users` and analysis in `prediction_history` in Workbench.
