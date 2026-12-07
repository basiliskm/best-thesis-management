# BeST · Thesis Management

Final project for **Coding Factory 10** (AUEB).

BeST is a web application that manages BSc theses from start to finish:

- professors publish thesis topics;
- students apply for a topic or propose their own;
- the supervisor approves the request, reviews the submitted versions and gives the grade.

It is a rebuild of an earlier Oracle APEX version, done as a Spring Boot REST API with an Angular frontend.

> Status: **skeleton**. The domain model, the database schema and the first endpoint are in place. Authentication, topics, the thesis workflow and the screens are added week by week (see [docs/01-domain-model.md](docs/01-domain-model.md)).

## Architecture

```
frontend/  Angular 22 (standalone components, Angular Material, Bootstrap)
   │  HTTP / JSON
   ▼
backend/   Spring Boot 4 · Java 21
   api/         REST controllers          (HTTP in, DTOs out)
   service/     use cases, transactions   (cross-aggregate rules)
   repository/  Spring Data JPA
   model/       domain model (DDD)        (business rules live here)
   core/        errors, CORS, OpenAPI, auditing
   │  JPA / Hibernate
   ▼
MySQL 8    schema owned by Flyway (db/migration), validated by Hibernate
```

### Domain model

- **Thesis** is the main aggregate. It holds its status history and its submitted versions.
  - Every status change goes through a method of `Thesis` (`approve`, `reject`, `submit`, `requestChanges`, `complete`, `withdraw`).
  - That method checks two things: that the move is allowed by `ThesisStatus`, and that the actor is the right person (the student or the supervisor).
- **ThesisTopic** is the second aggregate: a topic from the catalogue, or a student proposal.
- **User** belongs to exactly one role: `STUDENT`, `PROFESSOR` or `ADMIN`. Each role has its own profile table.

Thesis states:

```
REQUESTED ──approve──▶ IN_PROGRESS ──submit──▶ UNDER_REVIEW ──complete──▶ COMPLETED
    │                       ▲                       │
    ├──reject──▶ REJECTED   └────request changes────┘
    └──withdraw─▶ WITHDRAWN
```

Errors map to HTTP status codes in `core/ErrorHandler`:

| Code | Meaning |
| --- | --- |
| 400 | invalid argument |
| 403 | wrong actor |
| 404 | not found |
| 409 | conflict or invalid state |

### Why these choices

- **Flyway, with Hibernate set to `validate`.** The schema is versioned SQL that a reviewer can read. Hibernate only checks that the entities match the schema, so a typo in an entity fails at start-up instead of silently altering the database.
- **Rules inside the entities.** A `Thesis` cannot reach an invalid state from any service, test or future endpoint. The services only add the rules that need more than one aggregate, such as one active thesis per student or topic capacity.

## Requirements

| Tool | Version |
| --- | --- |
| JDK | 21 |
| Node.js | 22+ |
| Docker | for MySQL and the integration tests |

## Run locally

1. **Configuration.** Copy `.env.example` to `.env` and fill in the two passwords. Both docker compose and the backend read this file.

2. **Database:**

   ```bash
   docker compose up -d
   ```

   MySQL runs on `localhost:3307`. Flyway creates the schema on the first backend start.

3. **Backend** (http://localhost:8080):

   ```bash
   cd backend
   ./gradlew bootRun
   ```

   - Swagger UI: http://localhost:8080/swagger-ui.html
   - OpenAPI JSON: http://localhost:8080/v3/api-docs

4. **Frontend** (http://localhost:4200):

   ```bash
   cd frontend
   npm install
   npm start
   ```

## Tests

```bash
cd backend && ./gradlew test      # domain unit tests, web slice tests, MySQL tests via Testcontainers
cd frontend && npx ng test        # component tests (Vitest)
```

The repository tests start a real MySQL with Testcontainers. Without Docker they are skipped, not failed.

## Build for deployment

```bash
cd backend && ./gradlew bootJar            # backend/build/libs/best-*.jar
cd frontend && npx ng build                # frontend/dist/best-frontend/browser
```

- Run the jar with `java -jar`, using the same `MYSQL_*` variables.
- In production the frontend calls `/api` on the same host, so a reverse proxy should serve the static files and forward `/api` to the backend.
