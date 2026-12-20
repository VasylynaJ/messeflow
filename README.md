# MesseFlow

MesseFlow is an independent portfolio project: a working prototype for exhibition financial management, accompanied by a Business Analysis and Product Ownership case study. It demonstrates a controlled workbook import and financial review workflow for a selected exhibition and reporting period.

> **Portfolio context:** This is a reconstructed case study, not a commissioned or verified Messe Berlin internal system. No Messe Berlin internal data, systems, research, adoption, or business outcomes are claimed. The Event Manager is an assumed target user.
>
> **Synthetic data:** All demo financial records and workbook figures are synthetic. Scenario A in the screenshots is a historical baseline. The current Scenario B contains pending expenses and incomplete OPEX; its Operating Profit and Financial Plan Achievement are unavailable/incomplete.

## Business problem and users

Exhibition financial review brings together Revenue, Operating Expenses (OPEX), and Financial Plans for an exhibition and period. The prototype makes financial confirmation state and data completeness visible so pending or incomplete values are not mistaken for final results.

The primary target user is an **assumed Event Manager** reviewing an exhibition's financial position. Other stakeholder roles in the portfolio are assumptions, not validated organizational roles.

## Capabilities

- Read the supported exhibition catalogue and identify demo/synthetic data.
- Review exhibition-scoped Revenue and OPEX transactions, summaries, statuses, and details.
- Import the supported four-sheet `.xlsx` workbook through upload, preview, validation, supported corrections/exclusions, and batch confirmation/cancellation.
- Confirm Revenue and OPEX records separately with evidence; batch confirmation does not financially confirm those records.
- Propose and decide supported shared OPEX allocations and view allocation history.
- Review Financial Plans, approve Draft plans, and resolve matching Approved plans explicitly when ambiguous.
- View backend-calculated KPIs, completeness, planned-versus-actual and deviation measures, and multi-exhibition comparisons.
- Use a Dashboard and browser-local Saved Reports configuration.

## Selected application screenshots

![Dashboard with historical baseline KPIs for Demo Exhibition A](portfolio/assets/screenshots/dashboard/dashboard-baseline-march-2027.png)
*Historical Scenario A snapshot: complete March 2027 baseline KPIs. Its Operating Profit and achievement are not current Scenario B results.*

![Current pending workflow Operating Expenses summary](portfolio/assets/screenshots/operating-expenses/operating-expenses-current-pending-summary.png)
*Scenario B snapshot: €40,050 confirmed eligible OPEX, €1,200 pending confirmation, and €800 pending allocation; the period is incomplete.*

![Analytics view with incomplete OPEX](portfolio/assets/screenshots/analytics/analytics-kpi-pending-workflow.png)
*Scenario B analytics snapshot: incomplete OPEX leaves Operating Profit and Financial Plan Achievement unavailable/incomplete.*

## Technology and architecture

| Layer | Technology |
|---|---|
| Frontend | React, TypeScript, Vite, React Router, Axios, Recharts |
| Backend | Java 17, Spring Boot, Spring Web, Spring Data JPA, Bean Validation, Apache POI |
| Database | PostgreSQL |

The browser frontend calls the Spring Boot REST API. During development, Vite serves the frontend on port `5173` and proxies `/api` requests to `http://localhost:8080`. The backend's domain services handle import and financial workflows, use Spring Data JPA for persistence, and provide the calculations and completeness information consumed by Analytics.

```mermaid
flowchart LR
    User[Event Manager] --> Browser[Browser]
    Browser --> Frontend[React and TypeScript frontend]
    Frontend -->|HTTP /api through Vite proxy| API[Spring Boot REST API]
    API --> Services[Import, financial domain, and analytics services]
    Services --> JPA[Spring Data JPA]
    JPA --> DB[(PostgreSQL)]
```

## Local prerequisites

- Java 17
- PostgreSQL running locally
- Node.js and npm
- PowerShell on Windows (the commands below use the repository's Windows Maven wrapper)

## Safe local setup

Use a **new disposable local database** for this prototype. The current configuration has Hibernate `ddl-auto: update`; starting the backend can create or update schema objects. Do not point it at production, shared, or otherwise valuable data.

Create a dedicated local login role and database using a local PostgreSQL administrator. In an interactive `psql` session connected to the `postgres` database, run:

```sql
CREATE ROLE messeflow_demo_app LOGIN;
CREATE DATABASE messeflow_demo OWNER messeflow_demo_app;
```

Then set the role password interactively in `psql`:

```text
\password messeflow_demo_app
```

The `\password` command prompts for the value without putting it in SQL history. If those local names are already in use, choose a new disposable database and role, then use their names in the environment settings below.

The root `.env.example` is a placeholder reference only. **Spring Boot does not load it automatically. Never put a real password in `.env.example`, YAML, source code, or a committed file.** Set datasource variables in the same PowerShell session that starts the backend:

```powershell
Set-Location <cloned-project-directory>
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/messeflow_demo'
$env:SPRING_DATASOURCE_USERNAME = 'messeflow_demo_app'
$dbSecret = Read-Host 'Local PostgreSQL application password' -AsSecureString
$env:SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
Remove-Variable dbSecret
.\mvnw.cmd spring-boot:run
```

Keep this terminal open while the backend runs. The password is supplied to the backend process through its environment; it is not saved by these commands. After stopping the backend with `Ctrl+C`, clear it from that PowerShell session:

```powershell
Remove-Item Env:SPRING_DATASOURCE_PASSWORD
Remove-Item Env:SPRING_DATASOURCE_URL
Remove-Item Env:SPRING_DATASOURCE_USERNAME
```

In a second PowerShell session, install frontend dependencies and start Vite:

```powershell
Set-Location <cloned-project-directory>\frontend
npm.cmd ci
npm.cmd run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`). The backend health endpoint is `http://localhost:8080/api/health`.

## Business Analysis portfolio

The portfolio is a reconstructed case study. Its requirements, stakeholder roles, process models, and success criteria are not presented as verified Messe Berlin decisions or research.

- [Portfolio overview and reading guide](portfolio/README.md)
- [Product case study](portfolio/01-product-overview/case-study.md)
- [BRD](portfolio/02-requirements/BRD.md), [Functional Design](portfolio/02-requirements/functional-design.md), and [User Stories and Acceptance Criteria](portfolio/02-requirements/user-stories-and-acceptance-criteria.md)
- [KPI Dictionary](portfolio/03-domain-and-data/KPI-dictionary.md), [PO Decision Register](portfolio/03-domain-and-data/PO-decision-register.md), and [ERD](portfolio/03-domain-and-data/ERD.mmd)
- [Architecture](portfolio/04-technical/architecture.md) and [API Reference](portfolio/04-technical/API-reference.md)
- [Demo Guide](portfolio/05-demo/demo-guide.md)

The seven BA phases are indexed in the [portfolio README](portfolio/README.md): Foundation, AS-IS/TO-BE, BPMN, Requirements, Use Cases and Stories, Data and Decision Analysis, and Requirements Management and Validation.

## Known limitations and security

- Authentication and authorization are not implemented. Workflow endpoints are unauthenticated and have no role enforcement. Use only in a controlled local/demo environment; do not expose the application to untrusted users or a public network.
- Hibernate schema update is enabled for local development; a versioned production database migration strategy is not established.
- The importer supports the implemented four-sheet workbook mapping only. Workbook template generation and additional mappings are outside the MVP.
- Period-allocation history is readable, but the public period-allocation proposal/decision workflow is unavailable.
- The exhibition catalogue is read-only. Ordinary direct Revenue and OPEX CRUD is not exposed.
- Saved Reports store configuration in the current browser profile; they are not server-synchronized.
- No formal OpenAPI specification or production deployment is included.
- All demo financial data is synthetic. Historical baseline figures must not be presented as complete current Scenario B results.
