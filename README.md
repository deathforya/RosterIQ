# RosterIQ

Smart Workforce Roster Management System.

RosterIQ is the DataStraw internship assessment project. It manages 30+ employees across
brands, operational processes and pods; generates monthly rosters; validates staffing
coverage; and detects scheduling conflicts through a deterministic feasibility engine.
The backend exposes authenticated REST APIs; the frontend provides login, domain
management screens and five roster views (company, pod, brand, process, employee).
See [the database design](docs/DATABASE_DESIGN.md).

---

## 1. Repository structure

```
RosterIQ/
├── backend/
│   ├── .env.example
│   ├── mvnw, mvnw.cmd, .mvn/wrapper/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/datastraw/rosteriq/
│       │   │   ├── RosterIqApplication.java
│       │   │   ├── config/       CorsProperties, WebConfig
│       │   │   ├── controller/   health, authentication and domain APIs
│       │   │   ├── service/      transactional business services
│       │   │   ├── dto/          request, response and error records
│       │   │   ├── exception/    GlobalExceptionHandler + custom exceptions
│       │   │   ├── security/     JWT security (SecurityConfig, BearerFilter, JwtService, AccountIdentity)
│       │   │   ├── entity/       12 JPA entities, 9 enums, auditable base
│       │   │   ├── repository/   12 Spring Data repositories
│       │   │   └── mapper/       (reserved layer package)
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-dev.yml
│       │       └── db/           domain, authentication and holiday migrations
│       └── test/
│           ├── java/.../controller/HealthControllerTest.java
│           ├── java/.../controller/PhaseTwoApiTest.java
│           ├── java/.../entity/EntityValidationTest.java
│           ├── java/.../repository/DomainPersistenceTest.java
│           ├── java/.../support/DomainFixtures.java
│           ├── resources/application.yml   (H2 in PostgreSQL mode, Flyway)
│           └── resources/db/h2/V3__unique_regional_holidays.sql
├── frontend/
│   ├── .env.example
│   ├── components.json                  (shadcn/ui config)
│   ├── index.html, vite.config.js, package.json
│   └── src/
│       ├── App.jsx, main.jsx, index.css
│       ├── assets/       rosteriq-mark.svg
│       ├── components/   ui/, layout/, PageHeader, ModulePlaceholder, HealthCard
│       ├── pages/        Overview + 7 navigation placeholders + 404
│       ├── layouts/      AppLayout
│       ├── services/     apiClient, healthService
│       ├── hooks/        useHealth, useSidebar
│       ├── context/      SidebarProvider, sidebarContext
│       └── utils/        cn, navigation, buttonVariants, badgeVariants
├── docs/
├── .gitignore
└── README.md
```

---

## 2. Technologies configured

### Backend
| Technology | Version / purpose |
|---|---|
| Java | source/target release **21** (built locally with JDK 25) |
| Spring Boot | **3.5.16** |
| Maven | wrapper **3.9.11** (`./mvnw` / `mvnw.cmd`) |
| Spring Web | REST API, MVC, embedded Tomcat |
| Spring Data JPA | persistence layer: 12 entities and 12 repositories |
| Spring Security | stateless API rules, health endpoint public |
| Flyway | versioned PostgreSQL schema migrations |
| PostgreSQL Driver | `org.postgresql:postgresql` (runtime scope) |
| Bean Validation | entity-level constraints; Hibernate validates on write |
| Spring Boot Actuator | `health` and `info` endpoints |
| Lombok | getters/setters on entities (annotation processing enabled) |
| JUnit 5 / MockMvc | tests |
| H2 | test-scope database in PostgreSQL compatibility mode |

> Spring Initializr now only generates Spring Boot 4.x projects, so the Boot 3.5.16 POM
> was authored directly and the Maven wrapper was generated with Maven 3.9.11.

### Frontend
| Technology | Purpose |
|---|---|
| React 19 + Vite 8 | SPA and build tooling |
| JavaScript (JSX) | no TypeScript in Phase 0 |
| Tailwind CSS 4 | utility styling via `@tailwindcss/vite` |
| shadcn/ui conventions | `components.json`, `cn()`, `Button`, `Card`, `Badge` primitives |
| Lucide React | icons |
| React Router 7 | client-side routing and nested layout |
| Axios | HTTP client with configurable base URL |
| TanStack Query 5 | server-state / health query |

---

## 3. Prerequisites

- JDK 21 or newer (the build targets Java 21 bytecode)
- Node.js 20+ and npm
- PostgreSQL 14+ (required at startup from Phase 1 onward: Flyway migrates and Hibernate validates the schema)
- Git (optional)

No global Maven installation is required — use the included wrapper.

---

## 4. Environment variables

Backend values can be supplied as real environment variables or placed in
`backend/.env` (copied from `backend/.env.example`). `application.yml` imports that file
optionally via `spring.config.import: optional:file:.env[.properties]`. `.env` files are
gitignored; only `.env.example` is committed.

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/rosteriq` | JDBC URL |
| `DB_USERNAME` | empty | Database user (never hardcoded) |
| `DB_PASSWORD` | empty | Database password (never hardcoded) |
| `DB_POOL_SIZE` | `10` | HikariCP maximum pool size |
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile |
| `JPA_DDL_AUTO` | `validate` | Hibernate schema strategy (Flyway owns the schema) |
| `FLYWAY_ENABLED` | `true` | Run versioned migrations on startup |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated allowed origins |
| `ACTUATOR_HEALTH_DETAILS` | `never` | Actuator health detail visibility |
| `JWT_SECRET` | required | Base64 encoding of at least 32 random bytes |
| `JWT_EXPIRATION_MS` | `3600000` | Access token lifetime in milliseconds |
| `SPRINGDOC_ENABLED` | true in dev | Enable Swagger UI and OpenAPI |

Frontend:

| Variable | Default | Description |
|---|---|---|
| `VITE_API_BASE_URL` | `http://localhost:8080` | Backend base URL used by Axios |

---

## 5. Setup and local run

### Backend

PowerShell:

```powershell
cd backend
Copy-Item .env.example .env
# Edit .env to set DB_USERNAME and DB_PASSWORD. Generate a per-environment JWT key.
$keyBytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($keyBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($keyBytes)
.\mvnw.cmd spring-boot:run
```

macOS / Linux:

```bash
cd backend
cp .env.example .env
# set DB_USERNAME and DB_PASSWORD in .env
export JWT_SECRET="$(openssl rand -base64 32)"
./mvnw spring-boot:run
```

Alternative after building:

```bash
java -jar target/rosteriq-0.1.0-SNAPSHOT.jar
```

The API listens on `http://localhost:8080`.

### Frontend

```powershell
cd frontend
npm install
Copy-Item .env.example .env
npm run dev
```

The app is served at `http://localhost:5173`.

Verify the integration:

```bash
curl http://localhost:8080/api/health
# {"status":"UP","application":"RosterIQ"}
```

The Overview page queries this endpoint and shows the backend service status.

---

## 6. Commands

| Purpose | Backend | Frontend |
|---|---|---|
| Install dependencies | automatic via wrapper | `npm install` |
| Run locally | `.\mvnw.cmd spring-boot:run` | `npm run dev` |
| Tests | `.\mvnw.cmd test` | — |
| Production build | `.\mvnw.cmd package` | `npm run build` |
| Lint | — | `npm run lint` |
| Preview build | `java -jar target\rosteriq-0.1.0-SNAPSHOT.jar` | `npm run preview` |

---

## 7. API

| Method | Path | Description | Auth |
|---|---|---|---|
| GET | `/api/health` | Application health, `{"status":"UP","application":"RosterIQ"}` | public |
| GET | `/actuator/health` | Spring Boot Actuator health | public |
| GET | `/actuator/info` | Actuator application info | admin or operations manager |

Errors from any controller are rendered by `GlobalExceptionHandler` as:

```json
{
  "timestamp": "2026-12-01T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/example",
  "validationErrors": {}
}
```

---

### Initial administrator

Start the backend once with its database settings and signing key so Flyway creates the schema. A database operator can then provision the first account. Generate a BCrypt hash with `htpasswd -nBC 12 admin` (Apache HTTP Server tools). Enter a unique password at the hidden prompts and copy the hash following `admin:`. In an authenticated `psql` session connected to the application database, run

```sql
\prompt 'Administrator email: ' admin_email
\prompt 'BCrypt hash: ' admin_hash
INSERT INTO user_accounts (id, username, password_hash, role, enabled, version, created_at, updated_at)
VALUES (gen_random_uuid(), :'admin_email', :'admin_hash', 'ADMIN', true, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
```

Call `POST /api/v1/auth/login` with JSON fields `username` and `password`. Send the returned `accessToken` in `Authorization: Bearer <token>`. `GET /api/v1/auth/me` returns the current account, role and linked employee ID. Account disabling and role changes take effect on the next request. Use HTTPS outside localhost.

### Domain API

In development, open `/swagger-ui.html` to explore requests, responses and errors or use `/v3/api-docs` for the OpenAPI document. Collection endpoints accept zero-based `page`, `size` and `sort`. Dates use `YYYY-MM-DD` and effective periods include both endpoints.

| Resource under `/api/v1` | Operations |
|---|---|
| `employees`, `brands`, `processes` | Create, filter, read, update and change status |
| `pods` | Create, search, read, update and assign or clear a lead |
| `assignments` | Create, filter, read by ID, employee or brand, revise and end |
| `brand-process-rules` | Create, filter, read by ID or brand and update operating days or staffing |
| `coverage-requirements` | Create, list, filter by rule, update and delete weekday overrides |
| `weekly-offs`, `availability` | Create, list by employee and update. Delete a weekly off or retrieve availability for one date |
| `leaves` | Submit, filter, read by ID or employee, approve, reject and cancel |
| `holidays` | Create, filter by region or inclusive date range, read, update and delete |

Admins and operations managers manage master data. Pod leads can read shared catalogs, inspect their own pod and its employees, and submit or review leave for their pod. For reviews, populate `user_accounts.employee_id` with the reviewer's employee UUID. Assign the employee as pod lead via `PATCH /api/v1/pods/{id}/lead` to give a pod-lead account access to that pod. Approval and rejection require a linked reviewer distinct from the applicant.

For a started, open assignment, a PUT with a future effective date closes the existing row the day before and returns a successor with its own ID. Use the end endpoint to close an assignment without a successor. Existing regional holiday duplicates must be reconciled before V3 can enforce uniqueness, including date collisions among global holidays.

## 8. Architecture notes

- Controllers only delegate to services; no business logic lives in controllers.
- JPA entities are not exposed; DTO records carry API payloads.
- Layer packages (`controller`, `service`, `repository`, `entity`, `dto`, `mapper`,
  `config`, `exception`, `security`) are in place. Phase 1 filled `entity` and
  `repository`; Phase 2 maps responses inside service transactions.
- Flyway owns the schema; Hibernate only validates it. See
  [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) for the full domain model and ER diagram.
- CORS is configured in `WebConfig` from `rosteriq.cors.allowed-origins`.
- Spring Security validates signed bearer tokens and loads the current enabled account for each authenticated request.
- Roster generation, conflict detection and manual roster editing are implemented in the
  `scheduling` package (`SchedulingFeasibilityEngine`, `MonthlyRosterGenerationService`)
  and `RosterService`; demo data can be seeded with the opt-in `ROSTERIQ_DEMO_SEED_ENABLED`
  flag and a first admin with `ROSTERIQ_ADMIN_BOOTSTRAP_ENABLED` (both off by default).
- The light theme uses neutral surfaces, white cards, subtle borders/shadows and a
  responsive sidebar that collapses behind a menu button on small screens.

---

## 9. Verification

Re-verified on 2026-12-02 after the compliance audit and cleanup:

| Command | Result |
|---|---|
| `.\mvnw.cmd -B clean test` | BUILD SUCCESS — **91 tests, 0 failures, 0 errors** (H2 PostgreSQL mode, Flyway V1–V4) |
| `.\mvnw.cmd -B clean package` | BUILD SUCCESS — executable jar `target/rosteriq-0.1.0-SNAPSHOT.jar` |
| `npm run lint` (oxlint) | 0 errors |
| `npm run build` (Vite 8.4.0) | built successfully |

Notes: tests run on H2 in PostgreSQL compatibility mode; a live PostgreSQL run and
browser/visual testing were not executed in this pass. Earlier phase results (24/30 tests)
are preserved in git history.

---

## 10. Scope and optional features

Implemented: domain management APIs + UI, JWT auth, demo data seeder (32 employees,
10 brands, 5 processes, 3 pods, single- and multi-resource brands, overlapping
assignments), monthly roster generation, conflict detection, coverage validation,
manual entry delete, and five roster views.

Not implemented (assessment-optional): roster export, notifications, approval workflows,
backup-resource recommendations, automatic regeneration after leave changes, refresh
tokens.

## 11. Tell Us How You Think

1. How did you model employees, brands, processes, pods, and their relationships?
Employees belong to pods; brands and processes are linked through BrandProcessRule; EmployeeAssignment connects employee to brand+process with effective dates, allocation and status. Coverage requirements attach to rules.

2. How does your system generate a roster and determine whether it satisfies the required constraints?
MonthlyRosterGenerationService loads domain data, evaluates each operating date, uses SchedulingFeasibilityEngine per employee, allocates by workload balancing with stable tie-breaking, persists entries and coverage-gap issues; validation re-runs feasibility and coverage.

3. How did you handle the difference between single-resource brands and brands with multiple employees?
Resource count emerges from assignment rows and minimum staffing, not a brand flag; single-resource brands have one active assignment, multi-resource have several.

4. What happens when an employee manages all processes for a brand but is unavailable on a required working day?
The feasibility engine flags the employee unavailable/leave/weekly-off; generation records a coverage gap issue and leaves the slot uncovered rather than fabricating coverage.

5. How does your system handle conflicting requirements or insufficient staffing?
Hard constraints are never violated; insufficient coverage is recorded as RosterIssue with HARD severity and counts; validation returns conflicts with explanations.

6. Which parts of the process did you automate, and which did you leave under human control? Why?
Automated feasibility, generation, conflict detection and revalidation; manual edits, approvals and publishing remain human-controlled to preserve operational judgment.

7. If the company doubled its team and brand count, what would you change about your solution?
Add pagination/batch processing, caching, background job queue for generation, and optimize repository queries; keep engine stateless.

8. If you had one additional week to work on this, what would you improve first?
Add manual roster entry editing in the UI (backend endpoints exist), cover pod-lead-scoped access and validate/conflicts with automated tests, add refresh tokens, roster export, and production hardening (non-default springdoc off, live PostgreSQL test run).

## 12. Known limitations

- The application now requires a reachable PostgreSQL instance at startup (Flyway + Hibernate validation).
- Pod leads are assigned after pod creation because pods and employees reference each other;
  see `docs/DATABASE_DESIGN.md` for the full rationale.
- The generated Maven wrapper needs internet access on first use to download Maven 3.9.11.
