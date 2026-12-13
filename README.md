# expat-helper

A starter document manager for people living abroad. Store files with S3-compatible object storage and keep searchable metadata in PostgreSQL.

## Run the full stack

With Docker Compose installed:

```sh
test -f .env || cp .env.example .env
docker compose up --build
```

Open the Vue app at [http://localhost:3000](http://localhost:3000). The API is also available at [http://localhost:8080/api/documents](http://localhost:8080/api/documents), Swagger UI at [http://localhost:8081](http://localhost:8081), and the generated OpenAPI JSON at [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs). pgAdmin is at [http://localhost:5050](http://localhost:5050), and the SeaweedFS filer UI is at [http://localhost:8888](http://localhost:8888). Sign in to pgAdmin with `PGADMIN_DEFAULT_EMAIL` and `PGADMIN_DEFAULT_PASSWORD` from `.env`; connect to PostgreSQL using host `postgres`, port `5432`, and the database credentials from that file.

Compose reads database and S3 credentials from the root `.env` file and passes them to the relevant services, including the Java backend. `.env` is ignored by Git; change its development values before using the app outside a trusted local environment. PostgreSQL data and uploaded files persist in named volumes. SeaweedFS provides the S3-compatible API at `http://localhost:9000`.

## Run backend and frontend separately

Start the services first with `docker compose up postgres seaweedfs`. Then run:

```sh
cd backend
set -a
. ../.env
set +a
mvn spring-boot:run
```

In another terminal:

```sh
cd frontend
npm install
npm run dev
```

Open the Vite URL shown in the terminal. It proxies `/api` requests to the backend.
The dev container installs frontend dependencies automatically on creation and forwards Vite's default port, `5173`.

Run `npm ci` and `npm run lint` in `frontend` with Node.js 24 to check the Vue frontend.

## Backend checks

With Java 25 installed, run `mvn -f backend/pom.xml verify` to test the backend and run Checkstyle, SpotBugs, and JaCoCo. The build workflow runs these checks separately so it can include available results in the job summary even if a check fails. Reports are uploaded as the `analysis-reports` artifact.

## API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/documents` | List document metadata |
| `POST` | `/api/documents` | Upload a multipart file (`name`, optional repeated `tags`, `file`) |
| `PUT` | `/api/documents/{id}` | Update name and tags |
| `GET` | `/api/documents/{id}/download` | Download the original file |
| `DELETE` | `/api/documents/{id}` | Delete metadata and stored file |

Uploads are limited to 50 MB. Documents can have up to 20 free-form tags (50 characters each); tags are trimmed and de-duplicated case-insensitively. On startup, `schema.sql` drops the legacy `category` and `expiry_date` columns from existing databases; existing categories are not converted to tags.

The backend generates its OpenAPI document from the Spring controller and DTOs. Docker Compose serves the interactive Swagger UI separately on port `8081`; browser origins allowed by CORS default to `http://localhost:3000`, `http://[::1]:3000`, `http://localhost:5173`, and `http://localhost:8081`. The backend's `CORS_ALLOWED_ORIGINS` environment variable replaces this list with a comma-separated list; when using Compose, pass it to the backend service explicitly.

## Configuration and production notes

The backend reads database and S3-compatible storage settings from environment variables. Copy `.env.example` to `.env` for local development; Spring itself does not load `.env`, so export its values as shown above when running the backend outside Compose. Before exposing this app beyond a trusted local environment, replace the development credentials, add authentication and authorization, and use managed secrets and encrypted connections. The current schema uses Hibernate `ddl-auto: update` as a development convenience; use versioned migrations for production.

# TODO

* [ ] Authentication
* [ ] Translation

# Disclaimer

This is just for demonstration. Do not use in production
