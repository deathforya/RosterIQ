# RosterIQ

RosterIQ helps operations teams build and validate monthly rosters for D2C brands. It combines client calendars, staffing minimums, and employee availability into a draft roster that managers can review, edit, and publish.

- [Hosted application](https://roster-iq-ivory.vercel.app/)
- [Hosted API health](https://rosteriq-backend-g4tx.onrender.com/api/health)
- [December 2026 demo roster](https://roster-iq-ivory.vercel.app/roster?month=12&year=2026)

The hosted demo requires a RosterIQ account. The December draft contains **1,308 assignments** and **46 uncovered requirements** for review. Its fictional dataset includes **32 employees, 25 brands, and 3 pods**. Twenty brands each have one dedicated employee.

## What you can do

- Generate a monthly roster and view it by company, pod, brand, process, or employee.
- Set operating days, holiday policies, minimum coverage, shift times, weekly offs, and employee availability.
- Review coverage gaps, overlapping shifts, and daily allocation conflicts. Validate manual edits and find eligible replacements for uncovered work.
- Review leave and comp-off requests. RosterIQ records the reviewer account and prevents reviewers with an employee profile from approving their own requests.

## Local setup

Install Java 21 or later, Node.js 22.12 or later, and PostgreSQL. Create an empty PostgreSQL database and a role that can create tables. Flyway applies the schema at startup.

### Backend

Copy [backend/.env.example](backend/.env.example) to `backend/.env`. Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for your local database. Set `JWT_SECRET` to a Base64-encoded 32-byte key. Generate one with `openssl rand -base64 32` or run this in PowerShell.

```powershell
$jwtBytes = New-Object byte[] 32
$jwtRandom = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$jwtRandom.GetBytes($jwtBytes)
$jwtRandom.Dispose()
[Convert]::ToBase64String($jwtBytes)
```

For a fresh local demo, set `ROSTERIQ_DEMO_SEED_ENABLED=true`. Set `ROSTERIQ_DEMO_SEED_ANCHOR_DATE=2026-12-01` to reproduce the December walkthrough. The seed runs only when the scheduling tables are empty.

To create a local admin account, set `ROSTERIQ_ADMIN_BOOTSTRAP_ENABLED=true` and choose values for `ROSTERIQ_ADMIN_USERNAME` and `ROSTERIQ_ADMIN_PASSWORD` in your local `.env`. After the first successful startup, set the bootstrap flag back to `false`.

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

On macOS or Linux, run `./mvnw spring-boot:run` from `backend`. The API runs on port 8080 by default.

### Frontend

Copy [frontend/.env.example](frontend/.env.example) to `frontend/.env`. The example points the frontend to the local API on port 8080. Start Vite in a separate terminal.

```powershell
cd frontend
npm ci
npm run dev
```

Open [the local frontend](http://localhost:5173) and sign in with your local account.

## Approach

React presents the roster and scheduling controls. Spring Boot applies the client rules, checks employee eligibility, and stores drafts and unresolved coverage gaps in PostgreSQL. The scheduler proposes assignments and eligible replacements, while managers review the gaps and decide when to publish.

1. **Data model.** Employees belong to pods, and a pod has an employee lead. Effective-dated assignments link an employee to a brand and process, with a percentage of daily capacity. Operating rules define client calendars and optional same-day shift windows. Coverage overrides raise or lower a rule's staffing target for a particular weekday.
2. **Generation and validation.** The Spring Boot scheduler derives a coverage target for every required brand, process, and day. It fills the targets with the fewest eligible employees first, respects daily allocation and overlapping time windows, and balances work among otherwise equivalent candidates. Validation rechecks the current inputs and counts eligible employees toward coverage. The React client exposes the results as a calendar and a daily coverage table.
3. **Single and shared staffing.** The fictional dataset has 32 employees across Customer Care, Commerce Growth, and Delivery Operations. Twenty of 25 brands each have one dedicated employee. The remaining five have two or three, including shared processes and one employee split across two brands. Ivory Spindle needs two support staff on Mondays. A pod roster covers the brand and process pairs assigned to that pod.
4. **A single employee becomes unavailable.** Review immediately shows the invalid assignment and the corresponding coverage gap. Find cover lists assigned employees who are eligible for that day and have room in their schedule. If the list is empty, a manager can update resource assignments or leave the gap visible.
5. **Conflicting rules and insufficient staffing.** Mandatory weekly offs, approved leave and comp-offs, unavailability, shift overlaps, and excess daily allocation block affected entries. Preferred weekly offs can be overridden for coverage and appear as advisory findings. Uncovered requirements block publishing.
6. **Automation and human decisions.** The application generates, validates, and proposes replacements. Managers control client rules, confirm reassignments, and publish. The daily model supports one optional same-day time window per brand-process rule. A blank window means the work can be placed flexibly within the employee's daily allocation.
7. **If the team doubled.** Index candidate assignments by brand, process, and date before generating, profile the resulting workload against realistic data, and switch to a constraint solver if the greedy pass leaves avoidable gaps. The browser already reads all pages of roster entries.
8. **With one more week.** Add incremental re-optimization after an absence, then measure how often it repairs a roster with fewer changes than a complete regeneration.

## Demo walkthrough

The hosted demo already has a December 2026 draft. Use a fresh local demo to repeat the generation and editing steps.

1. In **Roster**, select **Company**, **December 2026**, and holiday region `IN`, then select **Generate roster**. Inspect the calendar and the coverage findings in the draft.
2. Switch to the **Brand** view for **Morrow & Loom**. In **Daily coverage**, compare December 10, when only Customer Support operates, with Sunday, December 13, when both processes operate. On December 14, **Ivory Spindle** shows a two-person Customer Support minimum.
3. In **Scheduling rules → Availability**, mark **Aanya Mehta** unavailable on December 17. Return to Morrow & Loom, validate the draft, and check **Daily coverage**. Both processes show a shortage for that day.
4. Add one-day assignments for an available relief employee with enough remaining capacity. Use **Find cover** for each process to replace the unavailable employee, then confirm both slots show **Covered**.

## Verification

- Backend tests and package build from `backend` with `.\mvnw.cmd verify` on Windows or `./mvnw verify` on macOS and Linux.
- Frontend checks from `frontend` with `npm run lint` and `npm run build`.
