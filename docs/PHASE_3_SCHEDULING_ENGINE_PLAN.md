# Phase 3 — Scheduling Engine Planning Document

**Status: Slices 1-2 implemented** (feasibility core + monthly roster generation). Slices 3+ not started. It must
not be treated as an instruction to build; Phase 3 requires explicit user authorization
after Phase 0/1/2 are preserved and verified. No code is added in this task.

Current state: Phases 0–2 complete; no roster/scheduling engine exists. The Phase 1 schema
(`docs/DATABASE_DESIGN.md`) and Phase 2 APIs (`docs/PROJECT_STATUS.md`) provide the inputs
described below. This plan is additive; it does not change existing entities, migrations,
auth, or business services.

---

## A. Scheduling engine objectives

Generate **monthly rosters** and validate them, deterministically, without relying on LLMs
for mandatory scheduling decisions.

1. **Generate monthly rosters.** Given a month (year + month), produce daily assignments
   for every working day, per brand + operational process, for a chosen scope (brand,
   process, pod, employee set, or organization).
2. **Support 30+ employees.** Scale to at least 30+ active employees across pods; no N+1;
   efficient queries; stable output.
3. **Handle multiple brands and processes.** One employee can serve several brands/processes;
   processes are reusable across brands; nothing is hardcoded per brand.
4. **Support single-resource and multi-resource brands.** A single-resource brand needs one
   employee per covered unit; a multi-resource brand needs N concurrent employees; resource
   count comes from assignments + minimum staffing, not a brand flag.
5. **Respect employee assignments.** Only `ACTIVE`, effective-in-period `EmployeeAssignment`
   rows with valid `allocationPercentage` count; total active allocation per employee ≤100%
   per date; `primaryAssignment` is a preference, not extra capacity; historical vs active
   periods handled.
6. **Respect brand-process operating calendars.** Per `BrandProcessRule.operatingDays`
   (Sunday is NOT automatically off; Sundays can be working days); `active` rules only;
   effective-from/to windows; `HolidayPolicy`.
7. **Respect employee weekly offs.** `EmployeeWeeklyOff` `active`, `dayOfWeek`, effective
   period; different patterns per employee; changes over time.
8. **Respect approved leaves.** Only `LeaveStatus.APPROVED` blocks allocation; `PENDING/
   REJECTED/CANCELLED` do not; leave spans inclusive `startDate`..`endDate`; `LeaveType`
   (`PLANNED_LEAVE`, `SICK_LEAVE`, `COMP_OFF`) doesn't change blocking, only metadata.
9. **Respect employee availability.** `EmployeeAvailability` `AVAILABLE`/`UNAVAILABLE` per
   date; `UNAVAILABLE` overrides a normally working day; one record per employee per date.
10. **Respect public holiday policies.** `PublicHoliday` (name/date/region; region nullable,
    V3-normalized); `HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS` keeps operating days on holidays;
    `HolidayPolicy.HOLIDAYS_OFF` suppresses a process on holidays; no hardcoded holidays;
    region scoping; holiday does not itself block individuals unless process rule says so.
11. **Respect minimum staffing requirements.** `BrandProcessRule.defaultMinimumStaff`
    (>0) as fallback; `CoverageRequirement.minimumStaff` (>0) per `dayOfWeek` + effective
    period overrides default; coverage evaluated per brand+process+day.

## B. Hard constraints (must never be violated in a generated/edited roster)

- **Employee cannot work while unavailable.** `EmployeeStatus != ACTIVE` excluded;
  `EmployeeAvailability.status = UNAVAILABLE` excluded; dates outside
  `joiningDate..relievingDate` excluded; one employee cannot be assigned two overlapping
  incompatible shifts on the same day.
- **Approved leave blocks allocation.** Any `LeaveStatus.APPROVED` leave overlapping the
  date removes the employee for that date; no double counting while on leave.
- **Weekly off blocks allocation.** An active `EmployeeWeeklyOff` for that weekday + effective
  period removes the employee for that date; weekly-off patterns vary per employee.
- **Inactive employees cannot be scheduled.** `EmployeeStatus.INACTIVE` excluded.
- **Inactive assignments cannot be used.** `AssignmentStatus != ACTIVE` excluded; assignment
  must cover the date (`effectiveFrom <= d < effectiveTo|null`); process/brand must be active
  where applicable.
- **Required process coverage must be satisfied.** On every operating day, staffing ≥
  effective `CoverageRequirement`/`defaultMinimumStaff`, with available qualified assigned
  employees; **only operating days** per `BrandProcessRule` require coverage; holidays handled
  by `HolidayPolicy`.
- **No overlapping incompatible shifts.** An employee cannot hold two assignments for the
  same coverage unit, nor total assigned units exceeding allocated capacity on a day.
- **No double-counting.** An employee cannot count as two resources for the same coverage
  requirement; cannot simultaneously satisfy two incompatible roles for one slot; allocation
  cannot exceed 100% per date.
- **No scheduling employees outside assignment.** An employee must have an active
  `EmployeeAssignment` for that brand+process.
- **Determinism.** Same inputs (seed/config) → same output; no randomness in mandatory
  decisions; no LLM-decided constraints.

## C. Soft constraints (optimization preferences, never overriding hard constraints)

- **Fair distribution of weekly offs.** Balance who gets weekends/off days.
- **Balanced employee workload.** Even out shift counts, hours, brand/process load per employee.
- **Employee preferences.** Prefer preferred days/shifts where compatible; `primaryAssignment`
  weighting; `AVAILABLE` preferences; weekly-off patterns; minimize preference violations.
- **Reduced unnecessary schedule changes.** Minimize diffs vs an existing/published roster;
  stability for employees across re-generation; respect manual edits.
- **Fair distribution of weekend duties.** Rotate weekend coverage; don't always reuse the
  same employees on Saturday/Sunday; track fairness over a month.
- Tie-breaking is explicit and stable (e.g., employeeCode order) for reproducibility.
- Configurable objective weights; soft constraints reported as `INFO` conflicts, not errors.

## D. Conflict detection

Detect and explain (not silently fix) at least:

- **Coverage gaps.** A brand+process operating day with assigned available staff < effective
  minimum; no staff assigned at all.
- **Insufficient staffing.** Partial coverage where more employees are needed; allocation
  sum < required; pool smaller than minimum even before exclusions.
- **Single-resource brand employee unavailable.** The sole required employee is inactive,
  on weekly off, on approved leave, or `UNAVAILABLE`; no substitute assigned.
- **Multi-resource brand partial unavailability.** Some but not all required concurrent
  resources available; coverage reduced below `minimumStaff`.
- **Conflicting employee assignments.** Overlapping incompatible shifts for one employee;
  total active allocation >100% on a date; assignment outside employment period.
- **Impossible scheduling requirements.** Minimum staffing > eligible assigned employee
  pool; contradictory rules; required coverage on a non-operating day; holiday policy vs
  operating-day contradiction; leave/weekly-off on a required working day for all; invalid
  or overlapping effective periods.

Conflicts are typed, scoped (brand/process/day/employee/assignment ids), include a
**machine-readable reason code** and **human-readable explanation**, and are returned in a
`conflicts[]` list; severity `HARD` vs `SOFT`. Manual editing triggers revalidation and
returns updated conflicts (Phase 3 feature, not implemented).

## E. Scheduling architecture

- **Separate scheduling engine from REST controllers.** Controllers stay thin; the engine
  is a service in its own package. APIs call the engine; the engine never depends on web.
- **Separation of concerns.** Input assembly (queries) → constraint model → candidate
  generation → constraint checks → conflict reporting → output DTO; persistence handled by
  repositories/services outside the pure engine core.
- **Keep scheduling logic deterministic.** No randomness in mandatory decisions; stable
  ordering; no time-of-day/timezone nondeterminism; reproducible runs; explicit seed for any
  soft-constraint randomization, still hard-constraint-safe. No LLM in mandatory scheduling.
- **Testable services and clear domain models.** Pure functions for per-day feasibility,
  coverage check, overlap check, effective-period check, holiday/operating-day resolution;
  no DB access inside pure checks; unit-test each; `@Transactional` only at boundary.
- **Don't use LLMs for mandatory scheduling decisions.** LLMs may suggest natural-language
  summaries or propose edits that are re-validated, but never override hard constraints or
  decide coverage/conflict outcomes. Mandatory rules are code, not prompts.
- **Explain every conflict.** Structured `Conflict{code, severity, scope, message, facts}`;
  no silent drops; infeasible inputs reported, not hidden.
- **Preserve current architecture.** Build on Phase 1 repositories/entities + Phase 2 DTO/
  service/auth conventions; no breaking changes; no new entities in this plan.

## F. Future API ideas (NOT implemented in this planning task)

> These are **proposals only**. No Phase 3 endpoints exist yet; do not implement without
> explicit authorization. Naming/security/pagination follow existing `/api/v1` conventions;
> generation likely `@Transactional`, secured `ADMIN`/`OPERATIONS_MANAGER`, JWT-protected.

- `POST /api/v1/rosters/generate` — generate a draft monthly roster for a scope; body e.g.
  `{year, month, brandIds?, processIds?, podIds?, preserveManualEdits?}`; returns roster +
  `conflicts[]`. No scheduling implemented now.
- `GET /api/v1/rosters` — list rosters (pagination/filtering: month, brand, status).
- `GET /api/v1/rosters/{id}` — get one roster with assignments.
- `GET /api/v1/rosters/{id}/conflicts` — list detected conflicts for a roster.
- `POST /api/v1/rosters/{id}/validate` — revalidate current roster; return updated
  `conflicts[]` without persisting changes. (No persistence/roster entity added here.)

Suggested future roster data (not created): a `Roster` + `RosterEntry` model generated from
existing sources, then revalidated. This plan does not create roster entities or migrations.

---

### Scope guardrails for Phase 3
Read-only now. No scheduling algorithm, no roster entity, no roster API, no DB migration, no
auth change, no service change, no frontend redesign, no dependency added. STOP.
