# RosterIQ Database Design

This document describes the Phase 1 domain model. It covers entity responsibilities,
relationships, constraints, and how the model supports the assessment scenarios without
embedding any scheduling logic.

> Note: This document was written in Phase 1. The schema has since gained the Phase 2
> `user_accounts` table (`V2__add_user_authentication.sql`, `UserAccount` / `UserRole`)
> and holiday uniqueness (`V3__unique_regional_holidays.sql`). See
> [PROJECT_STATUS.md](PROJECT_STATUS.md).

---

## 1. Entity responsibilities

| Entity | Table | Responsibility |
|---|---|---|
| `Employee` | `employees` | A person employed by the organisation, identified by a unique code and email, belonging to exactly one pod. |
| `Pod` | `pods` | An operational team. May designate one employee as its lead. |
| `Brand` | `brands` | A client brand whose staffing rules are managed dynamically. |
| `OperationalProcess` | `operational_processes` | A reusable process definition (e.g. Customer Support, NDR). Not named `Process` to avoid Java/SQL ambiguity. |
| `EmployeeAssignment` | `employee_assignments` | Links an employee to a brand + process for a dated period, with allocation and status. This is the core many-to-many-with-attributes entity. |
| `BrandProcessRule` | `brand_process_rules` | Operating requirements for one process inside one brand: working days, holiday policy, active flag, default minimum staff and effective period. |
| `CoverageRequirement` | `coverage_requirements` | Per-day override of the default minimum staffing for a brand-process rule. |
| `EmployeeWeeklyOff` | `employee_weekly_offs` | A recurring weekly off day for an employee, with its own effective period and active flag. |
| `EmployeeAvailability` | `employee_availability` | A date-specific availability override for an employee (one record per employee per date). |
| `LeaveRequest` | `leave_requests` | A leave/comp-off request. Only `APPROVED` requests are intended to block allocation. |
| `PublicHoliday` | `public_holidays` | A dated, region-scoped holiday record. No holidays are hardcoded in code. |

All entities inherit from `AbstractAuditableEntity`, which supplies `createdAt`,
`updatedAt` and an optimistic-locking `@Version` field. All identifiers are application-
assigned `UUID` values. All enums are persisted with `@Enumerated(EnumType.STRING)` as
`VARCHAR` columns and are checked by database constraints.

### Enums

| Enum | Values |
|---|---|
| `EmployeeStatus` | `ACTIVE`, `INACTIVE` |
| `BrandStatus` | `ACTIVE`, `INACTIVE` |
| `ProcessStatus` | `ACTIVE`, `INACTIVE` |
| `AssignmentStatus` | `ACTIVE`, `INACTIVE`, `CANCELLED` |
| `HolidayPolicy` | `WORK_ON_PUBLIC_HOLIDAYS`, `HOLIDAYS_OFF` |
| `AvailabilityStatus` | `AVAILABLE`, `UNAVAILABLE` |
| `LeaveType` | `PLANNED_LEAVE`, `SICK_LEAVE`, `COMP_OFF` |
| `LeaveStatus` | `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED` |
| `UserRole` | `ADMIN`, `OPERATIONS_MANAGER`, `POD_LEAD` |

---

## 2. Relationships and foreign keys

| Relationship | Cardinality | Foreign key | Lazy? |
|---|---|---|---|
| Employee → Pod | many-to-one (required) | `employees.pod_id → pods.id` | yes |
| Pod → Employee (lead) | many-to-one (nullable during setup) | `pods.lead_employee_id → employees.id` | yes |
| EmployeeAssignment → Employee | many-to-one (required) | `employee_assignments.employee_id → employees.id` | yes |
| EmployeeAssignment → Brand | many-to-one (required) | `employee_assignments.brand_id → brands.id` | yes |
| EmployeeAssignment → OperationalProcess | many-to-one (required) | `employee_assignments.operational_process_id → operational_processes.id` | yes |
| BrandProcessRule → Brand | many-to-one (required) | `brand_process_rules.brand_id → brands.id` | yes |
| BrandProcessRule → OperationalProcess | many-to-one (required) | `brand_process_rules.operational_process_id → operational_processes.id` | yes |
| BrandProcessRule → operating days | element collection | `brand_process_operating_days.brand_process_rule_id → brand_process_rules.id` | yes |
| CoverageRequirement → BrandProcessRule | many-to-one (required) | `coverage_requirements.brand_process_rule_id → brand_process_rules.id` | yes |
| EmployeeWeeklyOff → Employee | many-to-one (required) | `employee_weekly_offs.employee_id → employees.id` | yes |
| EmployeeAvailability → Employee | many-to-one (required) | `employee_availability.employee_id → employees.id` | yes |
| LeaveRequest → Employee | many-to-one (required) | `leave_requests.employee_id → employees.id` | yes |
| LeaveRequest → reviewer | plain UUID reference with FK | `leave_requests.reviewed_by → employees.id` | n/a |
| PublicHoliday | standalone | none | n/a |

All relationships are unidirectional and `FetchType.LAZY`; there are no bidirectional
collections and no cascade chains. Entities are never returned directly by a controller,
so circular JSON serialization cannot occur.

The pod-lead FK is added after both tables are created in `V1__create_initial_domain_schema.sql`
to avoid a circular DDL dependency (pods ↔ employees).

---

## 3. How the model represents the assessment scenarios

### Single-resource vs multi-resource brands

Resource count is not a column or an enum. It emerges from assignment rows:

- **Single-resource brand**: exactly one active `EmployeeAssignment` row exists for the
  brand (optionally for one process).
- **Multi-resource brand**: several active `EmployeeAssignment` rows exist for the same
  brand, each with its own `allocationPercentage`.

Adding or removing a resource is a data change, never a code change.

### Multiple employees sharing a process

`EmployeeAssignment` has a composite of `employee_id`, `brand_id` and
`operational_process_id`, with **no** unique constraint across them. Therefore:

- many employees can be assigned to the same brand;
- many employees can be assigned to the same process within a brand;
- one employee can be assigned to several brands and processes;
- overlapping/historical periods are legal, distinguished by `effectiveFrom` /
  `effectiveTo` and `status`.

`findConflictingActiveAssignmentPeriods` is deliberately not expressed as a uniqueness
constraint. `EmployeeAssignmentRepository.findActiveAssignmentsOnDate(...)` provides the
query needed for conflict validation in a later phase.

### Brand operating days vs employee weekly offs

These are independent concepts stored in separate tables:

- `BrandProcessRule.operatingDays` (via `brand_process_operating_days`) describes when a
  process is expected to run for a brand, e.g. all seven days for Customer Support or
  Monday–Friday for NDR.
- `EmployeeWeeklyOff` describes when an individual employee is unavailable on a recurring
  basis, e.g. Saturday for one employee and Sunday for another.

Nothing assumes Sunday is a universal off day. Effective periods on both structures allow
patterns to change over time.

### Public holidays

`PublicHoliday` rows are region-scoped data. `BrandProcessRule.holidayPolicy` decides how a
process treats them:

- `WORK_ON_PUBLIC_HOLIDAYS`: operating days remain operating days on holidays;
- `HOLIDAYS_OFF`: a holiday suppresses allocation for that process.

No specific national or regional holiday list is coded into the application.

### Assignment changes over time

An assignment change is recorded as a new row rather than an in-place overwrite:

1. close the current row by setting `effectiveTo` and optionally `status = INACTIVE`;
2. insert a new row with a new `effectiveFrom`, allocation and status.

`findActiveAssignmentsOnDate(...)` selects rows whose `[effectiveFrom, effectiveTo]`
interval contains a date, so historical rosters can be reconstructed.
`BrandProcessRule` and `CoverageRequirement` follow the same effective-period pattern.

---

## 4. Constraints and validation

**Database-level**

- Primary keys on every table (plus a composite PK on `brand_process_operating_days`).
- Unique: employee code, employee email, brand name, process code,
  `(employee_id, day_of_week, effective_from)` for weekly offs,
  `(employee_id, availability_date)` for availability.
- Foreign keys listed in section 2; `ON DELETE` behaviour is left to database defaults.
- `CHECK` constraints for every enum column, allocation between 1 and 100,
  positive minimum staffing, and all `effectiveFrom`/`effectiveTo`, joining/relieving and
  leave date ranges.
- Indexes on all frequently queried foreign keys, dates, statuses and the composite
  `(brand_id, operational_process_id)` and `(employee_id, effective_from)` lookups.

**Bean Validation**

- Employee code/email format, required names, joining/relieving date order.
- Allocation percentage 1–100; assignment effective date order.
- Positive default and per-day minimum staffing; effective date order on rules, coverage
  and weekly offs; leave date order.
- Pod lead must belong to the pod that declares the lead.

`GlobalExceptionHandler` from Phase 0 remains the centralized error structure. Phase 1
added no API endpoints; Phase 2 added REST APIs under `/api/v1` on top of this schema.

---

## 5. Schema management

- Flyway owns the schema. Migrations applied in order: `V1__create_initial_domain_schema.sql`
  and `V2__add_user_authentication.sql` under `src/main/resources/db/migration`;
  `V3__unique_regional_holidays.sql` under `src/main/resources/db/postgresql`
  (H2 test variant in `src/test/resources/db/h2`). See [PROJECT_STATUS.md](PROJECT_STATUS.md).
- Production/default `spring.jpa.hibernate.ddl-auto` is `validate`; Hibernate never creates
  or alters tables.
- Tests use the same migration on an H2 database in PostgreSQL compatibility mode
  (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`) with `ddl-auto: validate`, so the migration
  itself is exercised on every test run rather than being bypassed by generated DDL.
- `FLYWAY_ENABLED` and `JPA_DDL_AUTO` can be overridden through environment variables.

---

## 6. ER diagram

```mermaid
erDiagram
    PODS ||--o{ EMPLOYEES : "has members"
    EMPLOYEES |o--o| PODS : "may lead"
    EMPLOYEES ||--o{ EMPLOYEE_ASSIGNMENTS : "holds"
    BRANDS ||--o{ EMPLOYEE_ASSIGNMENTS : "staffed by"
    OPERATIONAL_PROCESSES ||--o{ EMPLOYEE_ASSIGNMENTS : "used by"
    BRANDS ||--o{ BRAND_PROCESS_RULES : "configures"
    OPERATIONAL_PROCESSES ||--o{ BRAND_PROCESS_RULES : "configured in"
    BRAND_PROCESS_RULES ||--o{ BRAND_PROCESS_OPERATING_DAYS : "operates on"
    BRAND_PROCESS_RULES ||--o{ COVERAGE_REQUIREMENTS : "overridden by"
    EMPLOYEES ||--o{ EMPLOYEE_WEEKLY_OFFS : "has off pattern"
    EMPLOYEES ||--o{ EMPLOYEE_AVAILABILITY : "has override"
    EMPLOYEES ||--o{ LEAVE_REQUESTS : "submits"
    EMPLOYEES |o--o{ LEAVE_REQUESTS : "reviews"

    EMPLOYEES {
        UUID id PK
        UUID pod_id FK
        VARCHAR employee_code UK
        VARCHAR email UK
        VARCHAR status
        DATE joining_date
        DATE relieving_date
    }
    PODS {
        UUID id PK
        VARCHAR name UK
        UUID lead_employee_id FK
    }
    BRANDS {
        UUID id PK
        VARCHAR name UK
        VARCHAR status
    }
    OPERATIONAL_PROCESSES {
        UUID id PK
        VARCHAR code UK
        VARCHAR status
    }
    EMPLOYEE_ASSIGNMENTS {
        UUID id PK
        UUID employee_id FK
        UUID brand_id FK
        UUID operational_process_id FK
        DATE effective_from
        DATE effective_to
        INTEGER allocation_percentage
        VARCHAR status
    }
    BRAND_PROCESS_RULES {
        UUID id PK
        UUID brand_id FK
        UUID operational_process_id FK
        VARCHAR holiday_policy
        BOOLEAN active
        INTEGER default_minimum_staff
    }
    COVERAGE_REQUIREMENTS {
        UUID id PK
        UUID brand_process_rule_id FK
        VARCHAR day_of_week
        INTEGER minimum_staff
    }
    EMPLOYEE_WEEKLY_OFFS {
        UUID id PK
        UUID employee_id FK
        VARCHAR day_of_week
        DATE effective_from
        BOOLEAN active
    }
    EMPLOYEE_AVAILABILITY {
        UUID id PK
        UUID employee_id FK
        DATE availability_date
        VARCHAR status
    }
    LEAVE_REQUESTS {
        UUID id PK
        UUID employee_id FK
        VARCHAR leave_type
        DATE start_date
        DATE end_date
        VARCHAR status
        UUID reviewed_by FK
    }
    PUBLIC_HOLIDAYS {
        UUID id PK
        VARCHAR name
        DATE holiday_date
        VARCHAR region
    }
```

---

## 7. Known design limitations

- A pod lead is assigned after the pod and employee exist, because both tables reference
  each other. `pods.lead_employee_id` is therefore nullable at the storage level; a
  service rule must require a lead before a pod is treated as fully configured.
  `PodRepository.findByLeadIsNull()` supports that check. Bean validation prevents a lead
  from belonging to a different pod.
- The weekly-off uniqueness constraint covers `(employee, day, effectiveFrom)`. Two
  overlapping periods starting on different dates are not blocked by the database;
  service-level overlap validation belongs to a later phase.
- Assignment conflict detection is available as a query only; no scheduling/validation
  service is part of this phase by design.
- `reviewedBy` is stored as a UUID with a foreign key to `employees`. The reviewer recorded
  by Phase 2 leave review is the employee linked to the authenticated `UserAccount`, which
  must be independent of the applicant.

## Phase 3 Slice 2 additions

### Roster tables (V4)
- `rosters`: `id`, `roster_month`, `roster_year`, `brand_id` (nullable), `pod_id` (nullable),
  `status` (`DRAFT`,`VALIDATED`,`PUBLISHED`), `generated_at`, `created_by` (FK user_accounts,
  nullable), `total_entries`, `uncovered_count`, `issue_count`, audit columns.
- `roster_entries`: `id`, `roster_id`, `employee_id`, `brand_id`, `operational_process_id`,
  `scheduled_date`, `status` (`SCHEDULED`,`CANCELLED`), audit columns.
- `roster_issues`: `id`, `roster_id`, `issue_date` (nullable), `brand_id` (nullable),
  `operational_process_id` (nullable), `issue_code`, `severity` (`HARD`,`SOFT`,`INFO`),
  `message`, `resolution_status` (`OPEN`,`RESOLVED`), audit columns.

Enums added: `RosterStatus`, `RosterEntryStatus`, `RosterIssueSeverity`, `RosterIssueStatus`.
