# Mini supermarket POS and inventory

## Run locally with Docker Compose

Install Docker with the Compose plugin, then create a local environment file:

```bash
cp .env.example .env
```

Set both passwords in `.env` before starting. Do not commit or share this file.

```bash
docker compose up -d --build
docker compose ps
docker compose logs -f backend
```

The backend listens on port 8080 and MySQL 8.0 on port 3306. The application database is `mini_supermarket` and its user is `supermarket`. To stop the containers without deleting the database volume, run `docker compose down`.

MySQL applies the initial passwords only when its data volume is first initialized. Editing `.env` later does not change existing MySQL accounts. Do not remove the volume if its data must be preserved.

## Run the backend in IntelliJ

Open `backend` as a Maven project using JDK 17. Start MySQL with `docker compose up -d mysql`, then set `MYSQL_PASSWORD` in the run configuration to match `.env` and run `BackendApplication`. The local datasource uses `localhost:3306`; Compose overrides the URL to use the `mysql` service.

## Database migrations

Flyway runs SQL files from `backend/src/main/resources/db/migration` on startup. V1 is intentionally empty because it was applied before the schema was written; V2 creates the initial schema. Add a new versioned migration for later changes rather than editing applied migrations. The schema is subject to team review.
