# BeST · Thesis Management

Final project for **Coding Factory 10** (AUEB).

BeST is a web application that manages BSc theses from start to finish:

- professors publish thesis topics;
- students apply for a topic or propose their own;
- the supervisor approves the request, reviews the submitted versions and gives the grade.

It is a rebuild of an earlier Oracle APEX version, done as a Spring Boot REST API with an Angular frontend.

> Status: **in progress**. Done so far: the domain model, the database schema, authentication (registration, login, JWT, roles) and the catalogue of thesis topics. The thesis workflow and the screens are added week by week (see [docs/01-domain-model.md](docs/01-domain-model.md)).

## Architecture

```
frontend/  Angular 22 (standalone components, Angular Material, Bootstrap)
   │  HTTP / JSON
   ▼
backend/   Spring Boot 4 · Java 21
   api/         REST controllers          (HTTP in, DTOs out)
   service/     use cases, transactions   (cross-aggregate rules)
   repository/  Spring Data JPA
   specification/ catalogue filters as JPA Specifications
   security/    JWT filter, access rules per route, 401 / 403 responses
   authentication/ login, token issue, first admin
   model/       domain model (DDD)        (business rules live here)
   core/        errors, OpenAPI, auditing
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
| 400 | invalid argument; for invalid fields, `errors` lists a message per field |
| 401 | not logged in, wrong password, expired or invalid token, deactivated account |
| 403 | wrong role for the route, or wrong actor |
| 404 | not found |
| 409 | conflict or invalid state |

### Authentication

- `POST /api/auth/register` creates a **student** account; public registration cannot create any other role.
- `POST /api/auth/login` returns a JWT, valid for 3 hours.
  - Send it as `Authorization: Bearer <token>`.
  - In Swagger, use the **Authorize** button.
- Professors are created by an admin with `POST /api/users/professors`.
- The first admin is created at start-up from `ADMIN_EMAIL` / `ADMIN_PASSWORD`, only if no admin exists yet.

Access is checked at two levels:

1. **Per route**, in `SecurityConfiguration`: which role may call which URL.
2. **In the domain**, for questions no route rule can answer, such as "are you the supervisor of *this* thesis?".

### Thesis topics

| Endpoint | Who |
| --- | --- |
| `GET /api/topics` (filters `q`, `departmentId`, `supervisorUuid`, `academicYear`, `status`, `mine`; paging and sorting) | everyone logged in |
| `GET /api/topics/{uuid}` | everyone logged in |
| `POST /api/topics`, `PUT /api/topics/{uuid}` | professors, on their own topics |
| `POST /api/topics/{uuid}/publish`, `/archive` | professors, on their own topics |

- A new topic starts as a **draft** in the professor's own department.
- Students see published topics only. Professors also see their own drafts and archived topics.
- A topic that someone may not see returns **404**, not 403, so its existence is not revealed.
- A topic becomes **ASSIGNED** when its places are full. Its places can never drop below the students already approved.

### Why these choices

- **Flyway, with Hibernate set to `validate`.** The schema is versioned SQL that a reviewer can read. Hibernate only checks that the entities match the schema, so a typo in an entity fails at start-up instead of silently altering the database.
- **The token subject is the user's UUID, not the email.** A UUID never changes, and a JWT payload can be read by anyone who holds the token.
- **The user is reloaded on every request.** A deactivated account is locked out at once, without waiting for its token to expire.
- **The first admin comes from `.env`, not from a migration.** A seeded password would be public in the repository and identical on every install.
- **Visibility is added by the server, not chosen by the client.** The filters a user picks are combined with a visibility rule (`TopicSpecification.visibleTo`) that is always applied. A screen that forgot to send a filter could therefore never show someone else's drafts.
- **Rules inside the entities.** A `Thesis` cannot reach an invalid state from any service, test or future endpoint. The services only add the rules that need more than one aggregate, such as one active thesis per student or topic capacity.

## Requirements

| Tool | Version |
| --- | --- |
| JDK | 21 |
| Node.js | 22+ |
| Docker | for MySQL and the integration tests |

## Run locally

1. **Configuration.** Copy `.env.example` to `.env` and fill in the empty values. Both docker compose and the backend read this file.
   - The two MySQL passwords.
   - `JWT_SECRET_KEY`: for example `openssl rand -base64 48`. The backend does not start without it.
   - `ADMIN_PASSWORD`: the password of the first admin.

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

- Run the jar with `java -jar`, using the same variables as `.env`.
- In production the frontend calls `/api` on the same host, so a reverse proxy should serve the static files and forward `/api` to the backend.
