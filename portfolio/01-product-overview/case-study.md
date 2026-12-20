# MesseFlow — Product Case Study

## Project framing

MesseFlow is an independent Business Analysis and Product Ownership portfolio case study accompanied by a working software prototype. It explores an exhibition financial management workflow for an **Event Manager**: review financial activity for an exhibition, distinguish confirmed information from pending work, compare actuals with a plan, and understand when the available data is incomplete.

This framing describes the portfolio concept. It is not a claim that the workflow was researched, validated or used inside Messe Berlin. No Messe Berlin internal systems, records or financial data were used.

## Business context and problem space

Exhibition financial oversight brings together Revenue, Operating Expenses and Financial Plans for a particular event and reporting period. A useful management view needs to show both financial values and their status: a pending transaction should not be mistaken for a confirmed actual, and incomplete inputs should not be presented as a final result.

MesseFlow prototypes a controlled way to bring workbook data into a supported exhibition catalogue, review and confirm eligible transactions, and see resulting actual-versus-plan measures. The project does not claim that it replaces an existing Messe Berlin process or that it delivers quantified time, cost or revenue improvements.

## Target user

**Primary target user: Event Manager.** The prototype supports an Event Manager reviewing financial information in an exhibition context. It provides catalogue selection, financial transaction views, plan status, import workflow and period-based analytics.

The prototype has no authentication or role management. The target user is a product-design assumption for this portfolio project, not a verified user-research finding.

## Product vision

Explore a clear, controlled view of an exhibition’s financial position by bringing Revenue, Operating Expenses and Financial Plans together, while making confirmation state, completeness and synthetic demo data visible.

This is the case-study vision used to explain the implemented prototype; it should not be read as an approved Messe Berlin product strategy.

## MVP scope and boundaries

### Implemented

- **Exhibition catalogue:** read-only API for three supported entries: ITB Berlin, Demo Exhibition A and Demo Exhibition B. Internal relationships use the catalogue database ID. Demo and synthetic-data classifications are available to the application.
- **Revenue:** exhibition-scoped list and detail views, period summary, pending/confirmed status, and a confirmation workflow. Records enter through the controlled import flow rather than ordinary direct CRUD.
- **Operating Expenses:** exhibition-scoped list and detail views, period summary, confirmation, and shared allocation proposal/decision workflows exposed by the API. Pending and unresolved allocation states remain distinct from eligible totals.
- **Financial Plans:** plan listing, resolution information and Draft-to-Approved workflow. Only matching Approved plans are eligible for analytics; ambiguous matches require explicit selection.
- **Excel Import:** upload, preview, row validation and supported correction/exclusion actions, batch confirmation and cancellation for the implemented `.xlsx` workbook mapping. Batch confirmation is separate from individual financial-record confirmation. Imported Revenue and ordinary OPEX remain pending; imported plans start as Draft.
- **KPI and financial analytics:** Revenue, Operating Expenses, Operating Profit, Financial Plan Achievement, planned-versus-actual measures, deviations and multi-exhibition comparison. Pending values, completeness and comparison warnings are represented by the backend response.
- **Frontend:** Dashboard, Exhibitions, Revenue, Operating Expenses, Financial Plans, Excel Import and Analytics pages, with shared exhibition context and local Saved Reports configuration.

### KPI behavior in the implementation

- **Revenue:** confirmed eligible Revenue for the exhibition and reporting period. Pending Revenue is shown separately and excluded from the confirmed value.
- **Operating Expenses:** confirmed eligible OPEX for the exhibition and reporting period. Pending confirmation and allocation values remain separate from the confirmed value.
- **Operating Profit:** Revenue minus Operating Expenses, calculated only when both inputs are complete.
- **Financial Plan Achievement:** based on actual Operating Profit and the selected matching Approved plan. When planned Operating Profit is positive, the API returns the actual-to-plan percentage. For zero or negative planned Operating Profit, the API returns an absolute variance instead of a percentage. An incomplete actual or ambiguous plan does not produce a final achievement percentage.
- **Planned vs Actual and deviation:** returned by the backend using the existing plan resolution and completeness rules. The frontend displays those results rather than recalculating the financial formulas.

These are descriptions of current implementation behavior, not a substitute for the missing approved KPI Dictionary or PO Decision Register.

## Prototype screenshots

The following application captures use synthetic financial data and illustrate different data states. Scenario A is historical and predates the pending expense records; Scenario B is the later incomplete workflow state.

![Exhibition catalogue showing Demo Exhibition A](../assets/screenshots/exhibitions/exhibition-catalogue-demo-a.png)
*Catalogue view with Demo Exhibition A identified as demo data.*

![Historical baseline Dashboard for March 2027](../assets/screenshots/dashboard/dashboard-baseline-march-2027.png)
*Historical Scenario A Dashboard snapshot. Its €33,200 Operating Profit and 94.86% achievement are not current complete Scenario B results.*

![Current pending workflow OPEX summary](../assets/screenshots/operating-expenses/operating-expenses-current-pending-summary.png)
*Scenario B shows confirmed and pending OPEX separately and marks the period incomplete.*

## What was delivered

- A modular Spring Boot backend using Java 17, PostgreSQL and Spring Data JPA.
- A React and TypeScript frontend using Vite, React Router, Axios and Recharts.
- REST endpoints for catalogue reads, financial reads and workflow transitions, Excel import, Financial Plan approval, analytics and exhibition comparison.
- A synthetic four-sheet demo workbook at `demo-data/messeflow-demo-workbook.xlsx`.

The project is presented as a working prototype and portfolio case study. No customer adoption, production deployment, financial benefit or operational outcome is asserted here.

## Synthetic demo data disclosure

**All demo financial records and workbook figures are synthetic.** The demo workbook contains the `Exhibition`, `Revenue`, `Operating Expenses` and `Financial Plan` sheets. ITB Berlin is a catalogue entry; that does not make its prototype financial records real. The application carries a synthetic-financial-data indicator so demo values can be identified.

## Technology

| Area | Implementation |
|---|---|
| Backend language | Java 17 |
| Backend framework | Spring Boot, Spring Web, Spring Data JPA and Bean Validation |
| Database | PostgreSQL |
| Workbook processing | Apache POI |
| Frontend | React, TypeScript and Vite |
| Routing and API | React Router and Axios |
| Charts | Recharts |

## Known limitations and outside-MVP work

- **Authentication and authorization:** not implemented. Financial confirmation, allocation decision and plan approval operations are unauthenticated and are suitable only for local/demo use; do not expose the API to untrusted users or a public network.
- **Catalogue administration:** no public create, edit or delete operations. The MVP supports the fixed catalogue and preserves exhibition identity/history.
- **Financial record administration:** ordinary direct Revenue and OPEX CRUD is not exposed. The supported entry route is workbook import followed by the available workflow transitions.
- **Workbook scope:** only the currently implemented four-sheet `.xlsx` mapping is supported. Template generation and additional mappings are outside this prototype scope.
- **Period allocation management:** the API can expose existing period-allocation history, but does not provide the complete public proposal/decision workflow for managing period allocations.
- **Database change management:** local development uses Hibernate `ddl-auto: update`; a versioned production migration strategy is outside this MVP.
- **Product evidence:** the workspace does not contain the approved BRD, Functional Design, User Stories, KPI Dictionary or PO Decision Register. Therefore, this case study reports observable implementation behavior and does not claim traceability to absent approval artifacts.
- **Validation and outcomes:** no user research, customer adoption, production operating history or measured financial benefit is claimed.
