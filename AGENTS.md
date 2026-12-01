# AGENTS.md — RosterIQ (SRMS)

> Context for AI coding agents taking over this project. **Read `docs/PROJECT_STATUS.md`
> and `docs/DATABASE_DESIGN.md` before making changes.** Keep this file accurate.

## 1. Project overview

**RosterIQ** — Smart Workforce Roster Management System (SRMS), a DataStraw internship
assessment. Monorepo. Future goal: manage 30+ employees across brands, operational
processes and pods; generate monthly rosters; validate staffing coverage; detect conflicts.
**Phase 3 Slices 1-3 complete** (feasibility core + monthly roster generation/persistence
+ roster REST APIs/conflict detection/manual editing in `com.datastraw.rosteriq`); later
slices not started.
Phases 0–2 are complete. See `docs/PHASE_3_SCHEDULING_ENGINE_PLAN.md`.

- Workspace root: `C:\Users\brawl\OneDrive\Desktop\SRMS`
- **Not a git repository** (no `.git`, no history, no uncommitted-change diff; never reset
  or recreate). No `AGENTS.md`/`CLAUDE.md`/memory prior to this file.
- Backend `backend/`, frontend `frontend/`, docs `docs/`, root `README.md`, `.gitignore`.
- Never commit secrets; `.env` files are gitignored; only `.env.example` is committed.

## 2. Actual technology stack & versions

### Backend (`backend/`)
- **Java 21** source/target bytecode; **JDK 25** installed; compiled with `release=21`.
- **Spring Boot 3.5.16** (`spring-boot-starter-parent`); **Spring Web**, **Spring Data JPA**,
  **Spring Security**, **Spring Boot Validation**, **Spring Boot Actuator**.
- **Maven** wrapper **3.9.11** (`mvnw`/`mvnw.cmd`; wrapperVersion 3.3.4; `only-script`, no
  wrapper jar; needs internet first run). No global Maven required.
- **PostgreSQL** (`org.postgresql:postgresql` runtime); driver pinned, **server not pinned**;
  **Flyway** `flyway-core` + `flyway-database-postgresql`.
- **Hibernate ORM 6.6.53.Final**; **Jakarta Bean Validation**; **Lombok** (optional;
  `maven-compiler-plugin` `<proc>full</proc>`; excluded from repackaged JAR).
- **Springdoc OpenAPI** `springdoc-openapi-starter-webmvc-ui` **2.8.17**.
- **JJWT 0.12.6** (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`); **BCrypt** (Spring Security
  `BCryptPasswordEncoder(12)`).
- **JUnit 5** + **MockMvc** + **Spring Boot Test**; **H2** test-scope (PostgreSQL mode).
- Artifact `com.datastraw:rosteriq:0.1.0-SNAPSHOT`; base package `com.datastraw.rosteriq`;
  JAR `backend/target/rosteriq-0.1.0-SNAPSHOT.jar`; Java sources compiled with `proc=full`.

### Frontend (`frontend/`)
- **React 19.3.1** + **React DOM 19.3.1**; **Vite 8.4.0**; **JavaScript/JSX, no TypeScript**;
  `@vitejs/plugin-react 6.3.0`. `@types/react`/`@types/react-dom` present but still JS.
- **Tailwind CSS 4.3.5** via `@tailwindcss/vite`; no `tailwind.config`; `@import 'tailwindcss'`;
  **shadcn/ui conventions** (`components.json`, `@/utils/cn`, `new-york`, `cssVariables:false`,
  baseColor slate); `@radix-ui/react-slot`.
- **React Router 7** (`react-router-dom`); **Axios**; **TanStack Query 5**;
  **Lucide React**; **oxlint**. No test runner; no auth wiring. `@`→`src` alias.
- name `rosteriq-frontend@0.1.0`. Scripts `dev`/`build`/`lint`/`preview`.

## 3. Directory structure

```
SRMS/
├── README.md  AGENTS.md  .gitignore  AI_Internship Assessment.pdf
├── docs/  DATABASE_DESIGN.md  PROJECT_STATUS.md  PHASE_3_SCHEDULING_ENGINE_PLAN.md
├── backend/
│   ├── pom.xml  mvnw  mvnw.cmd  .mvn/wrapper/  .env.example
│   └── src/
│       ├── main/java/com/datastraw/rosteriq/
│       │   ├── RosterIqApplication.java            (@SpringBootApplication @ConfigurationPropertiesScan)
│       │   ├── config/        CorsProperties WebConfig JwtProperties OpenApiConfig
│       │   ├── controller/    health auth + 11 domain controllers
│       │   ├── service/       AuthService HealthService + 11 domain services + Records
│       │   ├── repository/    15 JpaRepository interfaces
│       │   ├── entity/        15 @Entity + AbstractAuditableEntity + entity.enums
│       │   ├── dto/           records (ApiError HealthResponse + nested Request/Response)
│       │   ├── mapper/        reserved (package-info only; no MapStruct)
│       │   ├── exception/     GlobalExceptionHandler + 3 custom exceptions
│       │   └── security/      SecurityConfig BearerFilter JwtService AccountIdentity
│       └── resources/ application.yml application-dev.yml db/migration db/postgresql
├── frontend/  package.json vite.config.js components.json src/...
└── (build outputs backend/target, frontend/dist, node_modules are artifacts, not source)
```

## 4. Backend package architecture

Clean layered, constructor injection, thin controllers, no business logic in controllers,
**DTOs not entities**, `@Transactional` service boundaries, no circular deps, no N+1
(`@EntityGraph`, joins; `open-in-view=false`; map inside transaction), no fake repos.

- `controller/`: `@RestController`, `@RequiredArgsConstructor`, `@Valid @RequestBody`,
  `@PageableDefault`, `@ParameterObject`; `POST→201`, `PATCH`, `DELETE→204`, base `/api/v1`.
- `service/`: `@Service`; class-level `@Transactional(readOnly=true)` + `@Transactional`
  on mutations; `PESSIMISTIC_WRITE` locking; `@Version` optimistic; `ResourceNotFoundException`/
  `DuplicateResourceException`/`BusinessValidationException`; shared `@Repository Records`
  helper. `AuthService`, `HealthService`.
- `repository/`: `JpaRepository<E,UUID>`; derived + `@Query`; `@EntityGraph`; no `@Modifying`.
- `entity/`: `@Entity`, app-assigned UUID `@Id`, `@Enumerated(STRING)`, LAZY unidirectional,
  `@Version`, Jakarta validation; `AbstractAuditableEntity` (`createdAt`,`updatedAt`,`version`,
  `@PrePersist`/`@PreUpdate`); `UserAccount`. Column-name gotchas: `EmployeeAvailability.date`
  -> `availability_date`, `PublicHoliday.date` -> `holiday_date`, `Pod.lead` ->
  `lead_employee_id`, `LeaveRequest.reviewedBy` is plain `UUID` + FK (not a JPA relation).
- `dto/`: Java records; nested `Request`/`Response` inside `*Dto`; `ApiError`.
- `exception/`: `GlobalExceptionHandler` `@RestControllerAdvice`; `ResourceNotFoundException`
  (404), `DuplicateResourceException` (409), `BusinessValidationException` (400);
  `DataIntegrityViolationException`/`OptimisticLockingFailureException` -> 409;
  `AuthenticationException` -> 401; `AccessDeniedException` -> 403;
  `MethodArgumentNotValidException` -> 400 + `validationErrors`; `ErrorResponseException`;
  `ErrorResponse` passthrough; catch-all 500; no stack traces/SQL/secrets.
  `ApiError{timestamp,status,error,message,path,validationErrors}`.
- `security/`: stateless JWT; `spring.autoconfigure.exclude=UserDetailsServiceAutoConfiguration`.
- `config/`: `CorsProperties`, `WebConfig`, `JwtProperties`, `OpenApiConfig`.
- `mapper/`: reserved empty package; no `@Mapper`/MapStruct.

## 5. Database entity overview

**Flyway-owned schema; `spring.jpa.hibernate.ddl-auto=validate`; `open-in-view=false`.**
App-assigned UUIDs. Auditing `created_at`,`updated_at`,`version`. `@Enumerated(STRING)`.
Unique + CHECK + FK + indexes. **15 `@Entity`** + `@MappedSuperclass AbstractAuditableEntity`:

| Entity | Table | Key fields |
|---|---|---|
| `Employee` | `employees` | `id`,`employeeCode`,`firstName`,`lastName`,`email`,`phone`,`status`,`pod`,`joiningDate`,`relievingDate` |
| `Pod` | `pods` | `id`,`name`,`description`,`lead`(→Employee,nullable,bootstrap) |
| `Brand` | `brands` | `id`,`name`,`description`,`industry`,`status` |
| `OperationalProcess` | `operational_processes` | `id`,`name`,`code`,`description`,`status` (not `Process`) |
| `EmployeeAssignment` | `employee_assignments` | `employee`,`brand`,`operationalProcess`,`effectiveFrom`,`effectiveTo`,`allocationPercentage`1-100,`primaryAssignment`,`status` |
| `BrandProcessRule` | `brand_process_rules` + `brand_process_operating_days` | `brand`,`operationalProcess`,`operatingDays`,`holidayPolicy`,`active`,`defaultMinimumStaff`,`effectiveFrom/To` |
| `CoverageRequirement` | `coverage_requirements` | `brandProcessRule`,`dayOfWeek`,`minimumStaff`,`effectiveFrom/To` |
| `EmployeeWeeklyOff` | `employee_weekly_offs` | `employee`,`dayOfWeek`,`effectiveFrom/To`,`active` |
| `EmployeeAvailability` | `employee_availability` | `employee`,`date`,`status`,`reason`; unique per employee+date |
| `LeaveRequest` | `leave_requests` | `employee`,`leaveType`,`startDate`,`endDate`,`status`,`reason`,`reviewedBy`; only `APPROVED` blocks scheduling |
| `PublicHoliday` | `public_holidays` | `name`,`date`,`region`,`description`; no hardcoded holidays; unique per date+region (V3) |
| `UserAccount` | `user_accounts` | `id`,`username`,`passwordHash`,`role`,`employee?`,`enabled`; BCrypt; no user returned with `passwordHash` |
| `Roster` | `rosters` | `id`,`month`,`year`,`brand?`,`pod?`,`status`,`generatedAt`,`createdBy`,`totalEntries`,`uncoveredCount`,`issueCount` |
| `RosterEntry` | `roster_entries` | `id`,`roster`,`employee`,`brand`,`operationalProcess`,`scheduledDate`,`status` |
| `RosterIssue` | `roster_issues` | `id`,`roster`,`issueDate?`,`brand?`,`operationalProcess?`,`issueCode`,`severity`,`message`,`resolutionStatus` |

**Enums (13, `entity.enums`)**: `EmployeeStatus{ACTIVE,INACTIVE}`, `BrandStatus{ACTIVE,INACTIVE}`,
`ProcessStatus{ACTIVE,INACTIVE}`, `AssignmentStatus{ACTIVE,INACTIVE,CANCELLED}`,
`HolidayPolicy{WORK_ON_PUBLIC_HOLIDAYS,HOLIDAYS_OFF}`, `AvailabilityStatus{AVAILABLE,UNAVAILABLE}`,
`LeaveType{PLANNED_LEAVE,SICK_LEAVE,COMP_OFF}`, `LeaveStatus{PENDING,APPROVED,REJECTED,CANCELLED}`,
`UserRole{ADMIN,OPERATIONS_MANAGER,POD_LEAD}`, `RosterStatus{DRAFT,VALIDATED,PUBLISHED}`,
`RosterEntryStatus{SCHEDULED,CANCELLED}`, `RosterIssueSeverity{HARD,SOFT,INFO}`,
`RosterIssueStatus{OPEN,RESOLVED}`. See `docs/DATABASE_DESIGN.md`.

## 6. Existing REST API modules

Base **`/api/v1`**; `GET /api/health` public; actuator `/actuator/health`,`/actuator/info`.
**No `/api` re-exposed entities.** Pagination/filtering on collections. 61 mappings incl. health.

- **Auth**: `POST /api/v1/auth/login`, `GET /api/v1/auth/me`
- **Employees** `/api/v1/employees`: `POST`, `GET`, `GET /{id}`, `PUT /{id}`, `PATCH /{id}/status`
- **Pods** `/api/v1/pods`: `POST`, `GET`, `GET /{id}`, `PUT /{id}`, `PATCH /{id}/lead`
- **Brands** `/api/v1/brands`: `POST`, `GET`, `GET /{id}`, `PUT /{id}`, `PATCH /{id}/status`
- **Processes** `/api/v1/processes`: `POST`, `GET`, `GET /{id}`, `PUT /{id}`, `PATCH /{id}/status`
- **Assignments** `/api/v1/assignments`: `POST`, `GET`, `GET /{id}`, `GET /employee/{id}`,
  `GET /brand/{id}`, `PUT /{id}`, `PATCH /{id}/end`
- **Brand-process rules** `/api/v1/brand-process-rules`: `POST`, `GET`, `GET /{id}`,
  `GET /brand/{brandId}`, `PUT /{id}`
- **Coverage** `/api/v1/coverage-requirements`: `POST`, `GET`, `GET /rule/{ruleId}`,
  `PUT /{id}`, `DELETE /{id}`
- **Weekly offs** `/api/v1/weekly-offs`: `POST`, `GET /employee/{id}`, `PUT /{id}`, `DELETE /{id}`
- **Availability** `/api/v1/availability`: `POST`, `GET /employee/{id}`,
  `GET /employee/{id}/date/{date}`, `PUT /{id}`
- **Leaves** `/api/v1/leaves`: `POST`, `GET`, `GET /{id}`, `GET /employee/{id}`,
  `PATCH /{id}/approve`, `PATCH /{id}/reject`, `PATCH /{id}/cancel`
- **Holidays** `/api/v1/holidays`: `POST`, `GET`, `GET /{id}`, `GET /range`, `PUT /{id}`,
  `DELETE /{id}`
- **Rosters** `/api/v1/rosters`: `POST /generate`, `GET`, `GET /{id}`, `GET /{id}/entries`,
  `GET /{id}/conflicts`, `POST /{id}/validate`, `POST /{id}/entries`,
  `PUT /{id}/entries/{entryId}`, `DELETE /{id}/entries/{entryId}`

Phase 2 services: `EmployeeService`, `PodService`, `BrandService`, `OperationalProcessService`,
`EmployeeAssignmentService`, `BrandProcessRuleService`, `CoverageRequirementService`,
`EmployeeWeeklyOffService`, `EmployeeAvailabilityService`, `LeaveRequestService`,
`PublicHolidayService`, `AuthService`, `HealthService`.
Swagger: `/swagger-ui.html`, `/v3/api-docs` (dev; `SPRINGDOC_ENABLED`).

## 7. Authentication & authorization architecture

- **JWT (JJWT 0.12.6), stateless**; `Authorization: Bearer <token>`; `BearerFilter`
  (`OncePerRequestFilter`, before `UsernamePasswordAuthenticationFilter`); per-request reload
  of `UserAccount` by `sub`, check `enabled`; no refresh; no sensitive claims; `toString`
  redacted; `JwtProperties` `toString` redacted. CSRF off, httpBasic off, formLogin off,
  `OPTIONS/**` permit-all, CORS `rosteriq.cors.allowed-origins`.
- **`POST /api/v1/auth/login`** public; `GET /api/v1/auth/me` authenticated. `Login` email
  `@NotBlank @Email`, password `@NotBlank @Size(max=72)`. No public registration. No seeded
  production admin; **bootstrap admin via DB SQL using BCrypt(12) hashes generated outside
  source control**, secure env secret. No hardcoded credentials.
- **BCrypt password hashing only** (`BCryptPasswordEncoder(12)`); `password_hash`.
- **Roles** `UserRole`: `ADMIN`, `OPERATIONS_MANAGER`, `POD_LEAD`; authorities `ROLE_*`.
  `hasAnyRole(ADMIN, OPERATIONS_MANAGER)` for admin ops; `anyRequest authenticated`;
  health/login/swagger/OPTIONS public. **Pod-scoping**: `AccountIdentity.checkPod/checkEmployee`
  — `POD_LEAD` restricted to own pod; `ADMIN`/`OPERATIONS_MANAGER` unrestricted.
- **Leave review**: approve/reject (and pod checks) require authenticated linked employee;
  **reviewer must be independent (not the applicant)**; `reviewedBy` set to reviewer employee;
  `PATCH cancel` for applicant/authorized. Unauthorized -> 403 `AccessDeniedException`;
  unauthenticated -> 401 `AuthenticationException`. (Known rollout: approval/rejection need
  an account linked to an employee other than the applicant.)
- **Frontend is not JWT-wired** (no `Authorization` header, no token store) despite cosmetic
  "Signed-in workspace/DS"; Phase 3 work.
- JWT signing secret **only** via `JWT_SECRET` env (`security.jwt.secret`, no default,
  `JwtProperties` fails fast if blank); `JWT_EXPIRATION_MS` default 3600000.

## 8. Flyway migration history

Order; **never modify already-applied V1/V2/V3; add new `Vn__*.sql`.** `ddl-auto=validate`.
`flyway.locations=classpath:db/migration,classpath:db/{vendor}`; `FLYWAY_ENABLED=true`.

| Version | File | Change |
|---|---|---|
| V1 | `backend/src/main/resources/db/migration/V1__create_initial_domain_schema.sql` | 12-table domain schema + `brand_process_operating_days`; UUID PKs; audit; FKs; CHECK; UNIQUE; indexes; `fk_pods_lead` added last; `status IN(...)`. |
| V2 | `backend/src/main/resources/db/migration/V2__add_user_authentication.sql` | `user_accounts`; `uk_user_accounts_username`; `fk_user_accounts_employee`; `ck_user_accounts_role`; `idx_user_accounts_employee`. No seeded users. |
| V3 (PostgreSQL) | `backend/src/main/resources/db/postgresql/V3__unique_regional_holidays.sql` | normalize region `UPPER(TRIM)`, empty→NULL; unique `uk_holiday_date_region` on `(holiday_date, COALESCE(region,''))`. **Reconcile existing duplicate holiday rows before applying.** |
| V3 (H2 tests) | `backend/src/test/resources/db/h2/V3__unique_regional_holidays.sql` | `UNIQUE NULLS NOT DISTINCT (holiday_date, region)` + region normalization. |
| V4 | `backend/src/main/resources/db/migration/V4__create_roster_tables.sql` | `rosters`, `roster_entries`, `roster_issues` tables; FKs; CHECK; indexes; audit columns. |

PostgreSQL-compatible; applied on PostgreSQL in production and **H2 in PostgreSQL mode** in
tests. No `flyway_schema_history` data in source.

## 9. Environment variables

**No hardcoded credentials; `.env` not committed; only `.env.example`.** `spring.config.import
optional:file:.env[.properties]`. PostgreSQL **must be reachable at startup**; production
`JPA_DDL_AUTO=validate`, `SPRINGDOC_ENABLED=false`, no test secrets.

Backend (`backend/.env.example`):
`DB_URL=jdbc:postgresql://localhost:5432/rosteriq`, `DB_USERNAME`, `DB_PASSWORD`,
`DB_POOL_SIZE=10`, `SPRING_PROFILES_ACTIVE=dev`, `JPA_DDL_AUTO=validate`, `FLYWAY_ENABLED=true`,
`CORS_ALLOWED_ORIGINS=http://localhost:5173`, `ACTUATOR_HEALTH_DETAILS=never`,
**`JWT_SECRET` (required; Base64-encoded random ≥32 bytes)**, `JWT_EXPIRATION_MS=3600000`,
`SPRINGDOC_ENABLED=true`. Pool `RosterIQHikariPool`. `SPRING_PROFILES_ACTIVE` default `dev`.
Frontend (`frontend/.env.example`): `VITE_API_BASE_URL=http://localhost:8080`.
No `JWT_SECRET`/`DB_PASSWORD`/`VITE_API_BASE_URL` committed; test uses test-only H2 + test JWT.

## 10. Build and test commands

```
# backend (Windows PowerShell; use ./mvnw on macOS/Linux)
cd backend
.\mvnw.cmd spring-boot:run
.\mvnw.cmd -B clean test
.\mvnw.cmd -B package
.\mvnw.cmd test

# frontend
cd frontend
npm install
npm run dev          # http://localhost:5173
npm run lint
npm run build
npm run preview

# required env before backend start (no hardcoded values)
#   DB_URL DB_USERNAME DB_PASSWORD JWT_SECRET  (+ optional DB_POOL_SIZE JPA_DDL_AUTO
#   FLYWAY_ENABLED CORS_ALLOWED_ORIGINS JWT_EXPIRATION_MS SPRINGDOC_ENABLED)
```

Health: `GET http://localhost:8080/api/health` -> `{"status":"UP","application":"RosterIQ"}`.
Swagger (dev): `/swagger-ui.html`, `/v3/api-docs`. `JWT_SECRET` must be set; PostgreSQL
must be running. **`mvnw clean test` on Windows can fail if a Java process holds
`backend/target/rosteriq-0.1.0-SNAPSHOT.jar`** — stop Java processes first. Never commit `.env`.
**Do not claim tests/build passed without executing.**

## 11. Completed phase summaries

- **Phase 0 — Foundation (complete).** Monorepo `backend/frontend/docs`, `.gitignore`,
  root `README`, `.env.example`; Spring Boot 3.5.16 + Maven wrapper + Java 21 on JDK25;
  layered architecture; env PostgreSQL (no hardcoded creds); `application.yml`/`application-dev.yml`;
  CORS localhost:5173; `GlobalExceptionHandler` `ApiError`; **`GET /api/health` -> UP
  RosterIQ** public; React 19 + Vite 8 + Tailwind4 + shadcn + Lucide + Router + Axios +
  TanStack Query; responsive sidebar/topbar shell + `/overview`,`/roster`,`/employees`,
  `/brands`,`/processes`,`/pods`,`/leaves-holidays`,`/settings`,`/overview` index,404;
  8 nav placeholders + Phase-0 dashboard; verified `mvnw test/package`, `npm lint/build`,
  runtime `UP`, CORS, Vite dev `200`.
- **Phase 1 — Domain model (complete).** 11 domain entities + `AbstractAuditableEntity`;
  8 domain enums; 11 repositories; Bean Validation; app-assigned UUID; LAZY; `@Version`;
  `@Enumerated(STRING)`; **Flyway `V1__create_initial_domain_schema.sql`**;
  `ddl-auto=validate`; H2 PostgreSQL tests;
  `docs/DATABASE_DESIGN.md`. No roster/scheduling. Verified `mvnw test/package`, 24->30.
- **Phase 2 — REST APIs & auth (complete).** ... (unchanged; see prior). Verified
  `mvnw clean test` 30/0/0; `npm lint/build`. No frontend auth, no roster.
- **Phase 3 Slice 1 — Deterministic scheduling feasibility core (complete).** ... (see prior).
  Tests: 19 new (49 total at that point).
- **Phase 3 Slice 2 — Monthly roster generation/persistence (complete).** Added `Roster`,
  `RosterEntry`, `RosterIssue` entities + `V4__create_roster_tables.sql`; repositories;
  `MonthlyRosterGenerationService` deterministic monthly generation with hard/soft
  constraints, workload balancing, coverage-gap issues, duplicate-generation protection,
  transactional persistence. Tests: 15 new (64 total at that point). Verified `mvnw clean test` +
  `mvnw package` + `npm lint/build`.
- **Phase 3 Slice 3 — Roster REST APIs, conflict detection & manual editing (complete).**
  Added `RosterController` (`/api/v1/rosters` generate/list/get/entries/conflicts/validate/
  manual entry CRUD), `RosterService` (validation, manual editing, pod scoping, published
  roster protection), `RosterDto`. Conflict detection reuses feasibility engine + live
  coverage checks and persists `RosterIssue` rows. Security: GET rosters accessible to
  authenticated (incl. POD_LEAD pod-scoped); mutations ADMIN/OPERATIONS_MANAGER. Tests:
  8 new (72 total). Verified `mvnw clean test` + `mvnw package` + `npm lint/build`.
- **Phase 4 — Frontend integration (complete).** ... (see prior).
- **Phase 8A — Demo data, README completion and git baseline (complete).** Added
  `DemoDataSeeder` (idempotent, profile-gated), README eight reasoning questions,
  initialized git baseline commit. Verified backend tests/package and frontend lint/build.
- **Phase 8B — Five roster views (complete).** Company/pod/brand/process/employee views in
  RosterPage with filters, employee detail panel, reused roster APIs. Verified lint/build.

## 12. Known technical debt

- **Not a git repository**; no history, no uncommitted diff, no commits; `.vscode`,
  `backend/target`, `frontend/dist`, `node_modules` artifacts in tree; `dist/`/`target/`
  regenerable; root `.gitignore` has rules but nothing tracked.
- **Frontend is not connected to Phase 2 auth**: `apiClient` sends no `Authorization`
  token; no login page/token store; cosmetic hardcoded `DS`, `Signed-in workspace`,
  `Development`. **Stale phase labels in app shell**: Sidebar `Phase 0 · Foundation` +
  "Platform setup and health monitoring"; Overview `Phase 0 foundation` + hardcoded list;
  `ModulePlaceholder` **"Module implementation is planned for Phase 1"**; frontend pages
  still placeholders ("no simulated data" for pages, but shell strings are hardcoded).
  Nav pages (Roster/Employees/.../Settings) not wired to `/api/v1`. Stale Phase-1 strings
  vs Phase-2 backend. `README` says no TypeScript while `@types/*` present; `Inter` named
  not loaded; inconsistent `cn` import; hardcoded shell values; no font/`@` lint alias in oxlint.
- **Pagination JSON**: Spring warns `Serializing PageImpl instances as-is is not supported`;
  no `@EnableSpringDataWebSupport(pageSerializationMode=VIA_DTO)`/`PagedModel`. Stable shape
  not guaranteed. (Page filtering works; tests don't pin JSON.)
- **Springdoc**: base `springdoc.api-docs.enabled=${SPRINGDOC_ENABLED:false}` +
  `swagger-ui.enabled=${SPRINGDOC_ENABLED:false}`; **`application-dev.yml` (active `dev`)
  defaults both to `${SPRINGDOC_ENABLED:true}`**; `backend/.env.example` sets `true`;
  swagger `/swagger-ui.html`; `use-fqn=true`. Warns "enabled by default; disable in
  production." No auth on `/actuator/info` beyond role. Tests don't assert Swagger.
- **Docs drift**: `docs/DATABASE_DESIGN.md` is Phase-1-titled; originally said V1 only /
  no auth user model / no new APIs / service-overlap later / no scheduling (some corrected);
  enum list now incl. `UserRole`. `README` previously had stale counts/header/tree; corrected.
  No `docs/AUTHENTICATION*`, no `docs/FLYWAY*`, no separate auth docs. `mapper` reserved empty.
- **Schema/runtime**: `EmployeeWeeklyOff` weekly-off overlap validated in service **and**
  DB unique on `(employee,day,effectiveFrom)`, but DB doesn't block overlapping periods
  with different start dates; assignment totals checked in service; no DB exclusion
  constraints for assignment/leave overlap. **Pod-lead two-step bootstrap**; `lead_employee_id`
  nullable; no service-enforced "lead required" on activation yet (schema allows NULL).
- **Security details**: `UserDetailsServiceAutoConfiguration` excluded (not on app class);
  no `UserDetailsService` impl; reviewer = employee-linked account; `LeaveRequest.reviewedBy`
  FK→`employees` (not `user_accounts`); `CANCELLED` self-cancel path differs; some
  `GET` authorizations list explicit `/api/v1/**` patterns; CORS allow-credentials +
  `*` headers; no CSRF. Pre-existing Phase-1 note about `applyPodScope` differences may need
  re-check. No production profile hardening; `SPRINGDOC_ENABLED`, `JPA_DDL_AUTO` must be
  set safely. `AI_Internship Assessment.pdf` not readable by agents lacking PDF input.
- **PostgreSQL**: `org.postgresql` pinned; **server version not pinned**; "PostgreSQL
  16.6" only a prior verification note; **no checked-in PostgreSQL test** (H2 PostgreSQL
  mode + separate PG V3); no Docker/compose; **V3 requires reconciling existing duplicate
  holidays first**. `clean` can fail on Windows if a Java process locks the JAR.
- **JWT secret provisioning** manual; no refresh/rotation; no account admin API; bootstrap
  admin via SQL; no frontend auth; no `AGENTS` prior; test secret test-only.
- `Page` filtering efficiency okay but `@EntityGraph`+pagination on ToOne safe; no `@OneToMany`.

## 13. Coding conventions

- **Don't** recreate project, reset git, overwrite, modify applied V1/V2/V3, hardcode
  credentials/JWT secret, expose entities, put business logic in controllers, return
  `passwordHash`, use field injection, use `@Transactional` on repository, enable eager
  loading, start scheduling, fake data, fake in-memory repos, claim unrun builds, connect
  to production DB. **Do** verify before changing; inspect entities/enums/repos/migration
  first; preserve Phase 0/1/2; additive migrations `Vn`; DTO records; constructor injection;
  `@Transactional` readOnly + `@Transactional`; `@Version` + pessimistic lock; centralized
  errors; `@Enumerated(STRING)`; UUID app-assigned; `open-in-view=false`.
- Match existing style: `@Getter @Setter @NoArgsConstructor`, explicit `@Column`,
  `@ForeignKey`, `@Index`, `@UniqueConstraint`, `@AssertTrue`, Java records DTOs,
  `@RestController` + `@RequiredArgsConstructor`, `@PageableDefault`, `@ParameterObject`,
  `@Valid`, `@Schema`, `@SecurityRequirements`. No comments unless asked (codebase has
  minimal comments; don't add noise). Frontend JSX + `cn()` + shadcn; responsive light
  theme; no TS; no unnecessary deps. Keep `docs` accurate; stop at requested phase.
- Tests: JUnit5 + MockMvc + Spring Data JPA testing; H2 PostgreSQL + Flyway; `@Transactional`
  rollback; no getter/setter-only tests; success + failure; mocked service tests where
  appropriate. Run `mvnw clean test`, `mvnw package`, `npm run lint`, `npm run build`;
  stop Java before `clean`. Frontend verification required.

## 14. Instructions for future AI coding agents

1. **Inspect before implementing.** Confirm `Phase 0/1/2` + this `AGENTS.md` +
   `PROJECT_STATUS.md` + `DATABASE_DESIGN.md`. Assume nothing; read exact fields/enums/
   repos/migration/security/tests. No production DB; no secret reads; no modification
   during inspection. 
2. **Preserve.** Keep Phase 0/1/2 working; `GET /api/health`; CORS; `GlobalExceptionHandler`;
   security; `open-in-view=false`; `ddl-auto=validate`; no entity exposure; no hardcoded
   credentials; `JWT_SECRET` env; no regressions; **don't redesign frontend**.
3. **Migrations.** Applied V1/V2/V3 are immutable; create `V4__*.sql` (PG + H2 if needed);
   never edit applied; `validate`. Reconcile data before constraints. No production apply.
4. **Implement only requested phase; STOP.** No scheduling/roster generation unless
   explicitly authorized. Phase 3 starts only after explicit user authorization; see
   `docs/PHASE_3_SCHEDULING_ENGINE_PLAN.md`. 
5. **Layering.** Thin controllers; `@Transactional` services; DTO records; custom
   exceptions; no fake repos; no circular deps; no N+1; no business logic in controllers.
6. **Auth.** JWT + BCrypt; roles `ADMIN/OPERATIONS_MANAGER/POD_LEAD`; pod scoping; leave
   reviewer independent + linked; no public registration; no hardcoded prod admin; 
   `JWT_SECRET` env; keep public surface minimal.
7. **Verification.** Run `.\mvnw.cmd clean test`, `.\mvnw.cmd package`, `npm run lint`,
   `npm run build`; fix all; **report actual results, never claim without executing**; note
   skipped PostgreSQL testing; stop Java before `mvnw clean`.
8. **Update docs.** Keep `AGENTS.md`, `PROJECT_STATUS.md`, `DATABASE_DESIGN.md`, `README`
   accurate; preserve useful content; record discrepancies; no secrets in docs.
9. **Frontend** is Phase-0 shell; don't alter unless asked; no JWT wiring in this phase.
