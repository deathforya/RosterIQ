# RosterIQ

RosterIQ generates and validates monthly coverage across D2C brands, processes, and operational pods. Operations managers can configure working rules, review coverage by date, and adjust a draft before publishing it.

- [Hosted application](https://roster-iq-ivory.vercel.app/)
- [Hosted API health](https://rosteriq-backend-g4tx.onrender.com/api/health)
- [December 2026 sample roster](https://roster-iq-ivory.vercel.app/roster?month=12&year=2026)

The hosted demo requires sign-in. Use the reviewer credentials shared with the submission.

## Local setup

Use Java 21 or later, Node.js 22.12 or later, and PostgreSQL. Create an empty PostgreSQL database and a role with permission to create tables in it. Flyway applies the schema at startup.

From `backend`, copy `.env.example` to `.env`. Set the database URL, username and password, and supply a Base64-encoded signing key. In PowerShell, generate one with:

```powershell
$jwtBytes = New-Object byte[] 32
$jwtRandom = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$jwtRandom.GetBytes($jwtBytes)
$jwtRandom.Dispose()
[Convert]::ToBase64String($jwtBytes)
```

For a fresh local demo, set `ROSTERIQ_DEMO_SEED_ENABLED=true` and optionally set `ROSTERIQ_DEMO_SEED_ANCHOR_DATE` to the first day of the month you want to show. Set `ROSTERIQ_ADMIN_BOOTSTRAP_ENABLED=true` and supply a local admin username and password in the bootstrap variables. Disable bootstrap after creating the account. The demo seeder only runs against an empty domain database. It preserves existing data.

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

In a separate terminal, copy `frontend/.env.example` to `frontend/.env` and start the client:

```powershell
cd frontend
npm ci
npm run dev
```

Open [the local frontend](http://localhost:5173) and sign in with your configured account. On macOS or Linux, use `./mvnw spring-boot:run` for the backend. The backend runs on port 8080 by default.

An admin or operations manager can approve an employee's leave or comp-off without having a linked employee profile. Leave decisions record the reviewer account, and linked reviewers cannot approve their own requests.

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

1. Generate a company roster for the seeded month. Show the calendar, then open a brand or a process view and compare coverage for a Sunday and the seeded public holiday.
2. Pick a working date for Aanya Mehta on Morrow & Loom, the fictional home textiles client she covers. In **Scheduling rules → Availability**, add an unavailable override for her on that date.
3. Return to **Roster**, select that brand and date in **Daily coverage**, and show both the availability conflict and the uncovered staffing count. Open **Find cover** to show the current eligible options.
4. Give another employee with room in their schedule a one-day assignment to the affected brand and process. Use **Find cover** to replace the unavailable employee, and show that coverage for that slot recovers.

## Verification

Run `.\mvnw.cmd test` from `backend`, and `npm run lint` and `npm run build` from `frontend`.
