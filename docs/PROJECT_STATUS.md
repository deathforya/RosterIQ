# Project Status — RosterIQ (SRMS)

**Last context synchronization:** 2026-12-01
**Current authoritative inventory:** [AGENTS.md](../AGENTS.md)
**Domain model:** [DATABASE_DESIGN.md](DATABASE_DESIGN.md)
**Phase 3 plan (not started):** [PHASE_3_SCHEDULING_ENGINE_PLAN.md](PHASE_3_SCHEDULING_ENGINE_PLAN.md)

## Phase summary

- **Phase 0: Complete.**
- **Phase 1: Complete.**
- **Phase 2: Complete.**
- **Phase 3: Slices 1-3 complete.**
- **Phase 4: Frontend integration complete (auth, roster calendar, conflict display, manual editing).**
- **Phase 8A: Demo data seeder, README reasoning questions, git baseline complete.**
- **Phase 8B: Five roster views implemented in frontend (company/pod/brand/process/employee).**

## Current verified implementation status

### Phase 0 — Foundation (Complete)
Production-oriented monorepo `backend/` + `frontend/` + `docs/` + root `README` + `.gitignore`.
Spring Boot **3.5.16**, **Java 21** bytecode on **JDK 25**, Maven wrapper **3.9.11**, layered
`com.datastraw.rosteriq`, env-var PostgreSQL (no hardcoded creds), `application.yml` +
`application-dev.yml`, CORS `http://localhost:5173`, `GlobalExceptionHandler` `ApiError`,
**`GET /api/health` -> `{"status":"UP","application":"RosterIQ"}`** public; React **19.3.1** +
Vite **8.4.0** + Tailwind **4.3.5** + shadcn + Lucide + React Router 7 + Axios + TanStack
Query; responsive shell + 8 nav placeholders + `/overview` index + 404; `.env.example`.
Independently re-verified: `mvnw clean test`, `npm run lint`, `npm run build`, runtime `UP`.

### Phase 1 — Domain model & Flyway (Complete)
**12 `@Entity`** (`Employee`, `Pod`, `Brand`, `OperationalProcess`, `EmployeeAssignment`,
`BrandProcessRule`, `CoverageRequirement`, `EmployeeWeeklyOff`, `EmployeeAvailability`,
`LeaveRequest`, `PublicHoliday`, `UserAccount`) + `@MappedSuperclass AbstractAuditableEntity`;
**9 enums** (8 domain + `UserRole`); app-assigned UUID; LAZY; `@Version`; `@Enumerated(STRING)`;
Bean Validation. **12 repositories.** **Flyway V1 + V2 + V3; `ddl-auto=validate`.**
`docs/DATABASE_DESIGN.md`. No scheduling.

### Phase 2 — REST APIs & JWT auth (Complete)
Base `/api/v1`. **13 controllers** = 11 domain + `AuthController` + `HealthController`.
**13 `@Service`** = 11 domain + `AuthService` + `HealthService` (+ `@Repository Records`).
**12 repositories.** DTO records (nested `Request`/`Response`); no entities returned;
**`open-in-view=false`**; `@Transactional`; `PESSIMISTIC_WRITE` + `@Version`; pagination +
filtering; `@EntityGraph` no N+1. Custom `ResourceNotFoundException`/`DuplicateResourceException`/
`BusinessValidationException`; `GlobalExceptionHandler` -> `ApiError{timestamp,status,error,
message,path,validationErrors}`; `MethodArgumentNotValidException`, `AccessDeniedException`,
`AuthenticationException`, `DataIntegrityViolationException`, `OptimisticLockingFailureException`,
etc.; no stack traces/SQL/secrets. **JWT JJWT 0.12.6** stateless `BearerFilter`; **BCrypt12**;
**`POST /api/v1/auth/login`**, **`GET /api/v1/auth/me`**; **no public registration**; no
`UserDetailsService`; `JWT_SECRET` env required; roles `ADMIN/OPERATIONS_MANAGER/POD_LEAD`;
pod-scoping; admin ops `ADMIN`+`OPERATIONS_MANAGER`; **leave reviewer independent + linked
(employee-linked `reviewedBy`)**; only `APPROVED` blocks scheduling. **Springdoc 2.8.17**
(dev `/swagger-ui.html`, `/v3/api-docs`, `SPRINGDOC_ENABLED`). **Frontend not JWT-wired.**

#### Endpoint inventory (61 mappings incl. `GET /api/health`)
See [AGENTS.md §6](../AGENTS.md). Summary:
- Auth `POST /api/v1/auth/login`, `GET /api/v1/auth/me`
- Employees `/api/v1/employees` + `PATCH /{id}/status`
- Pods `/api/v1/pods` + `PATCH /{id}/lead`
- Brands `/api/v1/brands` + `PATCH /{id}/status`
- Processes `/api/v1/processes` + `PATCH /{id}/status`
- Assignments `/api/v1/assignments` + `GET /employee/{id}`,`GET /brand/{id}`,`PATCH /{id}/end`
- Brand-process rules `/api/v1/brand-process-rules` + `GET /brand/{brandId}`
- Coverage `/api/v1/coverage-requirements` + `GET /rule/{ruleId}`,`DELETE /{id}`
- Weekly offs `/api/v1/weekly-offs` + `GET /employee/{id}`,`DELETE /{id}`
- Availability `/api/v1/availability` + `GET /employee/{id}`,`GET /employee/{id}/date/{date}`
- Leaves `/api/v1/leaves` + `PATCH /{id}/approve|reject|cancel`,`GET /employee/{id}`
- Holidays `/api/v1/holidays` + `GET /range`,`DELETE /{id}`
- `GET /api/health`, `GET /actuator/health`, `GET /actuator/info`

## Flyway migration history
- **V1** `db/migration/V1__create_initial_domain_schema.sql` — 12-table domain schema.
- **V2** `db/migration/V2__add_user_authentication.sql` — `user_accounts`.
- **V3 (PG)** `db/postgresql/V3__unique_regional_holidays.sql` — holiday uniqueness + region norm.
- **V3 (H2 test)** `src/test/resources/db/h2/V3__unique_regional_holidays.sql`.
Applied V1/V2/V3 immutable; `classpath:db/migration,classpath:db/{vendor}`. Never modify;
add `V4__*`. See [AGENTS.md §8](../AGENTS.md).

## Test verification status
- `.\mvnw.cmd -B clean test` -> **BUILD SUCCESS; 72 tests; 0 failures; 0 errors**; Flyway
  applied V1+V2+V3 on H2 PostgreSQL mode; `ddl-auto=validate`; runs inside one container.
- Independently re-run during context synchronization on 2026-12-01 (no application changes).
- `npm run lint` (oxlint) -> no errors; `npm run build` (Vite 8.4.0) -> success.
- Previously reported (not reproduced here): **PostgreSQL 16.6** run; packaged-JAR smoke;
  `mvnw package`. **No checked-in PostgreSQL test**; H2 PostgreSQL mode only. No production
  DB connected; no secrets used. Frontend has no test runner.

## Known issues / technical debt
Summarized; full list in [AGENTS.md §12](../AGENTS.md).
- **Not a git repository**; no history/uncommitted diff; `target/`, `dist/`, `node_modules/`,
  `.vscode/` present; `.gitignore` rules but nothing tracked.
- **Frontend not JWT-wired**; no login/token; cosmetic `DS`/`Signed-in workspace`/`Development`;
  **stale phase labels** `Phase 0 · Foundation`, `Phase 0 foundation`, `Module implementation
  is planned for Phase 1`; pages placeholders not wired to `/api/v1`; `Inter` not loaded;
  inconsistent `cn`; hardcoded shell; `@types` + "no TypeScript".
- **Docs drift corrected in place**: `DATABASE_DESIGN.md` updated for V2/V3, `UserRole`, auth
  user model; README header/counts. `mapper` reserved empty. No `AUTHENTICATION*`/`FLYWAY*` docs.
- **Pagination** `PageImpl` JSON unstable warning; no `PagedModel`/`@EnableSpringDataWebSupport`.
- **Springdoc** dev-enabled vs prod-disabled; warns disable in prod; `SPRINGDOC_ENABLED=false`
  recommended for production; `JPA_DDL_AUTO=validate`.
- **Pod lead two-step bootstrap**; `lead_employee_id` nullable; no service "lead required".
- **Weekly-off overlap**: service + DB unique `(employee,day,effectiveFrom)`; DB doesn't block
  different starts; assignment totals in service; no DB exclusion constraints.
- **Security**: `UserDetailsServiceAutoConfiguration` excluded; no `UserDetailsService`;
  reviewer = employee-linked account; `reviewedBy`→`employees` (not `user_accounts`);
  `CANCELLED` self-cancel differs; CORS allow-credentials + `*`; no CSRF; no prod hardening;
  `/actuator/info` role; pod-scoping details need re-check; `applyPodScope` note.
- **JWT**: manual secret; no refresh/rotation; no account-admin API; bootstrap admin via SQL;
  `JWT_SECRET` required non-blank; test-only secret; `toString` redacted. No hardcoded prod admin.
- **PostgreSQL**: server not pinned; 16.6 only prior note; no Docker/compose; no PG test;
  **V3 reconcile existing duplicate holidays first**; PG-only SQL can't be H2-validated fully.
- **Windows `mvnw clean`** can fail if a Java process holds `target/*.jar`; stop Java first.
- **`AI_Internship Assessment.pdf`** not readable by agents lacking PDF input.

## Phase 3 — Slices 1-3 (Complete): Feasibility core + monthly roster generation + roster REST APIs

Added pure (no DB/Spring transaction dependency) scheduling feasibility engine under
`com.datastraw.rosteriq.scheduling`:

- `scheduling/model`: `SchedulingFeasibilityRequest`, `SchedulingFeasibilityResult`,
  `SchedulingViolation`, `ConstraintType`, `SchedulingViolationCodes`.
- `scheduling/engine`: `SchedulingFeasibilityEngine` (implements `SchedulingFeasibilityValidator`).
- `scheduling/validation`: `SchedulingFeasibilityValidator`.
- `scheduling/service`: `SchedulingFeasibilityService` (orchestration using existing repos).
- `scheduling/exception`: `SchedulingException`.

Implemented checks (HARD violations): employee active + employment period; brand/process
active; active assignment covering date; duplicate assignment detection; weekly-off
conflict (effective period); availability unavailable; approved-leave conflict (pending/
rejected/cancelled do not block); global vs region-scoped public holidays with
`HolidayPolicy` (WORK_ON_PUBLIC_HOLIDAYS vs HOLIDAYS_OFF); active/effective brand-process
rule; operating day; insufficient coverage via default/override minimum staff;
region-scoped holiday applicability.

Result returns eligible flag, ids, date, violations (code + constraint type + message),
human-readable explanation. Deterministic ordering. No roster generation APIs, no roster
entities, no migrations, no auth changes.

Tests: `SchedulingFeasibilityEngineTest` — 19 unit tests covering all required scenarios.
Total backend tests now 49 (was 30). `mvnw clean test` BUILD SUCCESS; `mvnw package`
BUILD SUCCESS. Frontend `npm run lint` (no errors) and `npm run build` success.

Known gaps: brand has no region field, so holiday region scoping uses request region
(default null => global only); allocation-total >100% across assignments not aggregated;
coverage pool is passed as a count rather than computed from candidates. Documented, not
silently mishandled.

### Slice 2 — Monthly roster generation & persistence

Added `Roster`, `RosterEntry`, `RosterIssue` entities and `V4__create_roster_tables.sql`
(rosters, roster_entries, roster_issues; FKs; CHECK; indexes; audit columns). Repositories:
`RosterRepository`, `RosterEntryRepository`, `RosterIssueRepository`. Enums:
`RosterStatus{DRAFT,VALIDATED,PUBLISHED}`, `RosterEntryStatus{SCHEDULED,CANCELLED}`,
`RosterIssueSeverity{HARD,SOFT,INFO}`, `RosterIssueStatus{OPEN,RESOLVED}`.

`MonthlyRosterGenerationService` orchestrates deterministic monthly generation:
loads active employees/assignments/rules/coverage/weekly-offs/availability/approved-leaves/
holidays; evaluates each operating date; uses `SchedulingFeasibilityEngine` for per-employee
eligibility; allocates by workload balancing with stable employee-code tie-breaking;
persists roster + entries + coverage-gap issues transactionally; duplicate-generation
protection by scope/month/year.

Tests: `MonthlyRosterGenerationServiceTest` — 15 integration tests (success, weekly-off,
approved leave, unavailable, holiday, non-operating, effective dates, insufficient coverage,
multi-brand/process, fair workload, deterministic, duplicate protection, persistence,
rollback, empty scope). Total backend tests 64. `mvnw clean test` BUILD SUCCESS;
`mvnw package` BUILD SUCCESS. Frontend `npm run lint`/`npm run build` success.

Known gaps (Slice 2): region is request-scoped (brand has no region field); allocation totals
>100% across assignments not aggregated; coverage pool passed as count; no shift durations;
no REST endpoints yet (Slice 3).

### Slice 3 — Roster REST APIs, conflict detection & manual editing

Added `RosterController` at `/api/v1/rosters`: generate, list (pagination/filter), get,
entries, conflicts, validate, manual entry create/update/delete. `RosterService` handles
validation, manual editing, pod scoping, published-roster protection. `RosterDto` with
nested request/response records. Conflict detection reuses `SchedulingFeasibilityService`
plus live coverage checks and persists `RosterIssue` rows; status becomes VALIDATED when
no hard conflicts.

Security: GET rosters accessible to authenticated users (incl. POD_LEAD, pod-scoped);
mutations require ADMIN/OPERATIONS_MANAGER. Cross-pod access returns 403.

Tests: `RosterApiTest` — 8 integration tests (generate, list, get, conflicts, validation,
manual delete, unauthorized, published restriction). Total backend tests 72. `mvnw clean test`
BUILD SUCCESS; `mvnw package` BUILD SUCCESS. Frontend `npm run lint`/`npm run build` success.

## Next planned development phase
**Phase 3 — Slices 2+ (not started).** Requires explicit user authorization. STOP after
Slice 1; do not start the next slice automatically. See
[PHASE_3_SCHEDULING_ENGINE_PLAN.md](PHASE_3_SCHEDULING_ENGINE_PLAN.md).
