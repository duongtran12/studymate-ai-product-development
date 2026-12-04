# StudyMate Development Setup

## Prerequisites

- Java 21
- Docker Desktop with Docker Compose
- Node.js 20 or newer and pnpm

## Local database

1. Copy `.env.example` to `.env`.
2. Replace the example database password with a local secret.
3. Start PostgreSQL with `docker compose up -d postgres`.
4. Check the service with `docker compose ps`.

The database is available at `localhost:5432` by default. Its data is kept in the Docker volume `postgres-data`.

## Backend

Run the Spring Boot application from the repository root:

```powershell
.\mvnw.cmd spring-boot:run
```

The application reads the `SPRING_DATASOURCE_*` and `SERVER_PORT` environment variables. Their local examples are listed in `.env.example`; production values must be supplied by the deployment environment and never committed.

The default local `dev` profile creates one `Demo Student` account (`demo@studymate.local`, password `studymate-demo`) after Flyway has applied migrations. The application supports registration and Bearer-token login; the React client stores the session token after login. Open `/login` or register a separate account before using protected pages.

This bootstrap account is restricted to the `dev` profile. A deployed environment must set an explicit non-dev profile and use Bearer-token authentication. The legacy `X-User-Id` header is disabled by default and enabled only in the isolated `test` profile for existing API integration tests. Never enable `studymate.auth.legacy-header-enabled` for a deployed application.

## Frontend

Run the following commands from `frontend/`:

```powershell
pnpm install
pnpm dev
```

Vite serves the development client at `http://localhost:5173`.

## Before opening a pull request

From the repository root, run the unified quality gate:

```powershell
.\scripts\verify.ps1
```

It stops on the first failure and runs these checks in order:

1. backend test suite (`.\mvnw.cmd test`);
2. frontend test suite;
3. frontend ESLint checks;
4. frontend production build.

The script uses the Node.js-provided `npm` command only to execute the existing package scripts; dependencies and the committed lockfile remain managed by pnpm. A developer who prefers pnpm can run the same gate with:

```powershell
.\scripts\verify.ps1 -FrontendRunner pnpm
```

After the gate passes:

1. Confirm that no `.env`, dependency directory, build output, or secrets appear in `git status`.
2. Link changed requirements, AI evidence, and verification results in the pull request.

## Continuous integration

GitHub Actions runs automatically for every push and pull request through `.github/workflows/ci.yml`.

- The backend job uses Java 21 and runs the complete Maven test suite against isolated H2 databases.
- The PostgreSQL migration smoke job starts PostgreSQL 17, launches the Spring Boot test context against it, and verifies that Flyway created the expected tables.
- The frontend job installs dependencies from `frontend/pnpm-lock.yaml`, then runs tests, ESLint and the production build.

The three jobs run independently, so a failed check identifies whether the backend suite, PostgreSQL startup/migrations or frontend needs attention.

Before merging a Pull Request, verify that **Backend tests**, **PostgreSQL migration smoke test** and **Frontend quality** are green in GitHub Actions, the branch has no conflicts, and the change description records any new verification steps.
