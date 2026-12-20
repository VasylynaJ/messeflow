# MesseFlow — Demo Guide

## Purpose and data notice

This walkthrough presents MesseFlow as a working Business Analysis / Product Ownership portfolio prototype for exhibition financial management. It demonstrates how an Event Manager can review synthetic Revenue, Operating Expenses and Financial Plans, distinguish confirmed from pending values, and inspect period-based analytics.

**All financial records and figures in this demo are synthetic.** The project is independent; it does not use Messe Berlin internal financial data, systems or production services and makes no claim of customer adoption or measured business benefit.

The workbook is available at [`demo-data/messeflow-demo-workbook.xlsx`](../../demo-data/messeflow-demo-workbook.xlsx). It has already been confirmed in the existing demo workflow. **Do not upload or confirm it again against the populated demo database.** Re-importing can create duplicate/conflict preview rows and is not needed to demonstrate the existing data. The import steps below explain the workflow and should only be exercised with a workbook that has not already been imported in a separately prepared demo environment.

## Prerequisites and startup

- Java 17 and the repository Maven wrapper.
- PostgreSQL running locally with the existing `messeflow` database and application role available.
- Node.js/npm and installed frontend dependencies (`frontend/node_modules`).
- The backend password available to the current PowerShell session as `SPRING_DATASOURCE_PASSWORD`. The application has no password fallback. Do not put the password in a command, source file or screenshot.

In PowerShell, start the backend from the repository root. The password prompt is masked; the value is placed in the process environment for this terminal session:

```powershell
Set-Location (git rev-parse --show-toplevel)
$dbSecret = Read-Host 'PostgreSQL application password' -AsSecureString
$env:SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
Remove-Variable dbSecret
.\mvnw.cmd spring-boot:run
```

Leave that terminal running. In a second PowerShell terminal, start the frontend:

```powershell
Set-Location (Join-Path (git rev-parse --show-toplevel) 'frontend')
npm.cmd run dev
```

Open the Vite URL shown in the terminal, normally `http://localhost:5173`. Vite proxies `/api` requests to the backend at `http://localhost:8080`. After stopping the backend with `Ctrl+C`, clear the password variable from its terminal with:

```powershell
Remove-Item Env:SPRING_DATASOURCE_PASSWORD
```

## Demo context

- **Exhibition:** Demo Exhibition A (`DEMO-A`). The frontend uses the catalogue record's generated database ID for API calls; the workbook identifies the exhibition by catalogue code.
- **Reporting period:** 1–31 March 2027 (`2027-03-01` through `2027-03-31`), period type `MONTH` in Analytics.
- The application header has a shared exhibition selector. Dashboard analytics follows the active shared reporting-period configuration; set the dates in Financial Analytics and refresh before capturing March Dashboard values.

## The two demo scenarios

These are distinct data states, not simultaneous expected results.

**Scenario A — baseline financial scenario (historical, before pending expense records):** Revenue €73,250; confirmed Operating Expenses €40,050; Operating Profit €33,200; planned Revenue €80,000; planned Operating Expenses €45,000; planned Operating Profit €35,000; Financial Plan Achievement 94.86%; Operating Profit variance (actual minus plan) −€1,800. These historical figures must not be described as the current complete Analytics result.

**Scenario B — current pending workflow scenario (latest verified):** confirmed OPEX €40,050; pending confirmation €1,200; pending allocation €800; expense 78 is pending confirmation, expense 79 is pending confirmation, and allocation 28 revision 3 is `PROPOSED` for €800 to Demo A and unconfirmed. Demo A's March OPEX summary is incomplete. Current Analytics returns Revenue €73,250 `COMPLETE`, OPEX `INCOMPLETE`, Operating Profit unavailable/incomplete, and Financial Plan Achievement `ACTUAL_INCOMPLETE`. Do not show the baseline Operating Profit or achievement as current values.

## Collected application screenshots

These are screenshots supplied in the project workspace. They document the screens as captured; they are not a guarantee that every displayed state remains live. The baseline and pending workflow states are separated below. All financial figures shown are synthetic.

### Scenario A — historical baseline

![Historical baseline Dashboard](../assets/screenshots/dashboard/dashboard-baseline-march-2027.png)
*Dashboard snapshot with complete historical March 2027 baseline KPIs for Demo Exhibition A.*

![Historical baseline Dashboard catalogue section](../assets/screenshots/dashboard/dashboard-catalogue-baseline.png)
*Lower Dashboard snapshot showing the historical chart and exhibition catalogue context.*

![Historical baseline planned-versus-actual charts](../assets/screenshots/analytics/analytics-planned-vs-actual-charts-baseline.png)
*Analytics snapshot of planned-versus-actual performance from Scenario A.*

![Historical baseline Operating Profit chart](../assets/screenshots/analytics/analytics-operating-profit-chart-baseline.png)
*Historical Scenario A chart: €33,200 actual versus €35,000 planned Operating Profit; not a current Scenario B result.*

### Scenario B — current pending workflow

![Current pending workflow OPEX summary](../assets/screenshots/operating-expenses/operating-expenses-current-pending-summary.png)
*Scenario B summary: €40,050 confirmed eligible, €1,200 pending confirmation and €800 pending allocation; OPEX is incomplete.*

![Pending Demo B shared expense details](../assets/screenshots/operating-expenses/shared-expense-source-detail-pending.png)
*Synthetic €800 expense detail for the Demo B source record, still pending confirmation.*

![Proposed allocation history for the shared expense](../assets/screenshots/operating-expenses/shared-allocation-proposal-history.png)
*Snapshot of a proposed ACTUAL_USAGE allocation toward Demo A; the allocation remains unconfirmed.*

![Analytics KPIs in the pending workflow state](../assets/screenshots/analytics/analytics-kpi-pending-workflow.png)
*Scenario B analytics snapshot: incomplete OPEX leaves Operating Profit and Financial Plan Achievement unavailable.*

![Analytics deviation analysis with incomplete actuals](../assets/screenshots/analytics/analytics-deviation-analysis-incomplete.png)
*Deviation view from the pending workflow context; incomplete actuals must not be interpreted as complete baseline results.*

### Supporting catalogue and workflow screens

![Demo Exhibition A in the exhibition catalogue](../assets/screenshots/exhibitions/exhibition-catalogue-demo-a.png)
*Catalogue screenshot showing Demo Exhibition A and the demo/synthetic indicators.*

![Revenue summary and transactions](../assets/screenshots/revenue/revenue-summary-and-transactions.png)
*Revenue page snapshot with synthetic transactions and the displayed period summary.*

![Approved Financial Plans list](../assets/screenshots/financial-plans/financial-plan-approved-list.png)
*Financial Plans list snapshot showing the approved March plan and planned values.*

![Approved Financial Plan details](../assets/screenshots/financial-plans/financial-plan-approved-detail.png)
*Plan detail snapshot showing its status, reporting dates and planned amounts.*

![Excel Import upload and batch history](../assets/screenshots/excel-import/excel-import-batch-history.png)
*Import page snapshot showing upload controls and recent batch history at capture time.*

![Excel Import Revenue preview](../assets/screenshots/excel-import/excel-import-revenue-preview.png)
*Preview screenshot with validated Revenue rows and created record identifiers.*

![Excel Import Operating Expenses preview](../assets/screenshots/excel-import/excel-import-opex-preview.png)
*Preview screenshot with validated OPEX rows and created record identifiers.*

![Analytics reporting period and Saved Reports](../assets/screenshots/analytics/analytics-period-and-saved-report.png)
*Analytics controls snapshot showing a selected reporting period and browser-local Saved Reports.*

## Walkthrough

### 1. Dashboard and exhibition context

1. Open **Dashboard** and confirm the current exhibition in the top header selector.
2. Select **Demo Exhibition A · DEMO-A** in the header selector. The Dashboard shows the selected catalogue entry and marks synthetic financial data.
3. If the Dashboard does not show the March 2027 period yet, continue to Financial Analytics, set the requested period, and return. Dashboard uses the active shared reporting period; it otherwise displays the backend's previous-full-month default.
4. Review the KPI cards and data-completeness state. The Dashboard presents confirmed performance; unavailable/incomplete values should remain visibly distinct from zero.

### 2. Exhibitions catalogue

1. Open **Exhibitions** from the sidebar.
2. Locate **Demo Exhibition A** and verify code `DEMO-A` and its demo/synthetic indicators.
3. Select the exhibition to set the Dashboard context. The catalogue is read-only in this MVP.

### 3. Excel Import: inspect existing batch and preview

1. Open **Excel Import**. Check **Recent import history** if the current browser session remembers the completed batch. Select that batch to inspect its status and preview; the page can reopen only batch IDs remembered in the current browser session.
2. Verify the four-sheet workbook result is grouped into Revenue, Operating Expenses and Financial Plans rows. Review row status, row-level errors, duplicate/conflict distinctions, batch warnings and persisted record IDs where shown.
3. An open preview batch exposes **Correct** only for Invalid rows, **Exclude row** where allowed, and selection boxes for Valid rows. Supported corrections are limited to description, category, amount, service dates, customer, partner, supplier and correction reason. Revalidation refreshes the preview.
4. In a first-time import of an unprocessed workbook in a separately prepared environment, the upload control accepts `.xlsx`; **Upload and preview** creates a batch but does not confirm financial records. Select only valid rows, then use **Confirm N selected valid rows** (the UI shows the selected-row count). **Cancel batch** is available for an open preview. These actions change backend state.
5. For this already-confirmed demo workbook, do not upload, reconfirm, exclude or correct its rows. If no completed batch appears because this browser session does not remember it, the backend has no global batch-list endpoint; leave import history as unavailable rather than uploading again.
6. Confirm the page's message that batch confirmation is separate: imported Revenue and ordinary OPEX remain pending financial confirmation, while imported Financial Plans remain Draft.

### 4. Revenue review and confirmation

1. Open **Revenue** with Demo Exhibition A selected.
2. Review the imported transaction list, statuses and synthetic-data notice. The page has a period summary form with **Period start**, **Period end** and **Show summary**.
3. Enter 1 March 2027 and 31 March 2027 and request the summary. Pending values are displayed separately and are not included in confirmed Revenue.
4. A pending eligible record can be opened from the detail action. If one is pending, enter a supporting evidence reference or description under **Confirm Revenue**, then choose **Confirm record**. This changes financial confirmation state; it is not the import batch confirmation.
5. The supplied demo records are expected to be already confirmed. Do not confirm them again; use this step only if a record is actually pending and the presenter has valid synthetic demo evidence to enter.

### 5. Operating Expenses review and confirmation

1. Open **Operating Expenses** and verify the exhibition context and synthetic-data marker.
2. Request the **Expense summary** for 1–31 March 2027 using **Show summary**. In the current scenario it returns €40,050 confirmed eligible, €1,200 pending confirmation and €800 pending allocation, with `incomplete: true`.
3. Review the expense table and **Shared allocations for this Exhibition** section. Open a row's details to inspect available allocation history and status.
4. Only when an expense is pending confirmation, provide its evidence reference or description and choose **Confirm expense**. An expense with unresolved required allocation must not be presented as confirmed eligible.
5. The original confirmed expense records remain confirmed, but the current scenario also contains expenses 78 and 79 in `PENDING_CONFIRMATION`. Do not confirm either pending record during this walkthrough; the verified pending summary and incomplete state are intentional.

### 6. Financial Plan review and approval

1. Open **Financial Plans**. Find the March 2027 plan and review its period, planned values and status.
2. The imported plan initially enters as Draft. If it is still Draft in the environment being demonstrated, choose **Approve** (or **Approve plan** in its detail view) and confirm the approval dialog. This changes the plan state.
3. In the existing completed demo dataset, the plan is expected to be Approved. Do not approve it again. Use **Check matching plans** for 1–31 March 2027 to verify eligibility and exact-period matching.
4. Only Approved plans with exact matching period boundaries are eligible. If multiple plans match, the UI requires explicit selection and does not silently choose one.

### 7. Analytics and KPI results

1. Open **Analytics** with Demo Exhibition A selected.
2. Set **Start date** to `2027-03-01`, **End date** to `2027-03-31`, and **Period type** to `MONTH`; choose **Refresh analytics**.
3. Confirm the page marks the data as synthetic, shows the Approved plan, and distinguishes confirmed, pending and completeness information. Review **Planned vs Actual**, **Deviation Analysis**, and charts. These values come from the backend; unavailable values are not treated as zero.
4. The following figures describe **Scenario A only**, the historical baseline before pending expense records were introduced. They are not the current complete Analytics result in Scenario B:

   | Measure | Expected value |
   |---|---:|
   | Revenue | €73,250.00 |
   | Operating Expenses | €40,050.00 |
   | Operating Profit | €33,200.00 |
   | Planned Revenue | €80,000.00 |
   | Planned Operating Expenses | €45,000.00 |
   | Planned Operating Profit | €35,000.00 |
   | Financial Plan Achievement | 94.86% |
   | Operating Profit variance (actual − plan) | −€1,800.00 |

   In Scenario A, achievement is actual Operating Profit divided by positive planned Operating Profit, multiplied by 100: €33,200 ÷ €35,000 × 100 = 94.857…%, displayed approximately as 94.86%. Operating Profit variance is €33,200 − €35,000 = −€1,800. In current Scenario B, incomplete OPEX makes Operating Profit and Financial Plan Achievement unavailable/incomplete.

5. If more than one matching Approved plan exists, explicitly select the intended plan before interpreting achievement. The prototype does not silently resolve ambiguity.
6. Return to **Dashboard**. Verify the reporting-period display is 1–31 March 2027 and its values/completeness agree with current Analytics. Do not expect Scenario A's historical Operating Profit or achievement while Scenario B is active.

### 8. Multi-exhibition comparison

1. In **Analytics**, keep the March 2027 period and use **Exhibition Comparison**.
2. Select at least two catalogue exhibitions using their checkboxes, then choose **Compare exhibitions**.
3. Review per-exhibition Revenue, Operating Expenses, Operating Profit and plan achievement, followed by completeness, synthetic indicators, warnings and any excluded-exhibition reasons.
4. Demo Exhibition B and other exhibitions without records for this period may show `INSUFFICIENT_DATA` or unavailable values. This is intentional: no financial figures are fabricated to fill gaps. The API may mark the comparison incomplete or not fully comparable and list exclusions.

## Known limitations and safe presentation

- Workflow APIs, including financial confirmation, shared allocation decisions and plan approval, are unauthenticated. Run only in the local/demo environment; do not expose the backend to untrusted users or a public network.
- The exhibition catalogue is read-only. Normal financial-record create/edit/delete actions are not exposed; controlled workbook import is the supported entry route.
- Import history is limited to recent batch IDs remembered in the current browser session; there is no global batch-list endpoint. A browser session that did not upload/remember a batch may not reopen its preview.
- The importer supports only the implemented four-sheet `.xlsx` mapping. Period-allocation history is readable, but the complete period-allocation decision workflow is not exposed publicly.
- KPI values are based on confirmed eligible records and backend completeness/plan-resolution rules. Pending or incomplete data must not be described as a final total.
- All figures are synthetic, local demo values. Do not present them as Messe Berlin financial results or as evidence of actual business impact.

## Portfolio screenshot checklist

Capture screenshots from the actual running application. Keep credentials, terminal secrets and personal information out of frame. No screenshots are included or claimed as captured by this guide.

### Scenario A — baseline historical state (requires a separately prepared baseline environment)

The current database is Scenario B. Do not imply that these baseline screenshots were captured from the current state.

1. **Dashboard — `/dashboard`:** Demo A, March 2027, synthetic marker and complete historical baseline KPI cards.
2. **Analytics — `/analytics` (baseline KPI/plan):** Revenue €73,250, OPEX €40,050, Operating Profit €33,200, approved plan and 94.86% achievement.
3. **Analytics — `/analytics` (baseline plan variance):** planned-versus-actual charts and −€1,800 Operating Profit variance.

### Scenario B — current pending workflow state

4. **Dashboard — `/dashboard`:** Demo A, March period, synthetic indicator and current incompleteness; do not show baseline Operating Profit or achievement as current.
5. **Operating Expenses — `/operating-expenses`:** €40,050 confirmed, €1,200 pending confirmation, €800 pending allocation, incomplete indicator and expense 79's latest proposed allocation revision.
6. **Analytics — `/analytics` (current KPI/plan):** complete Revenue, incomplete OPEX, unavailable/incomplete Operating Profit and `ACTUAL_INCOMPLETE` plan-achievement status.
7. **Analytics — `/analytics` (current comparison):** selected exhibitions, current warnings, completeness and excluded reasons.

### Supporting workflow and catalogue screens (capture the state actually visible)

8. **Exhibitions — `/exhibitions`:** supported catalogue rows, `DEMO-A` code and explicit demo/synthetic classification.
9. **Excel Import — `/import`:** batch status, row groups/statuses and persisted IDs only if the existing batch is accessible; do not re-upload the workbook.
10. **Revenue — `/revenue`:** March summary, transaction states and synthetic marker.
11. **Financial Plans — `/financial-plans`:** plan values, Approved status, matching March period resolution and eligibility; do not imply current achievement is available.

On the Operating Expenses page, null pending fields are displayed as “No pending amount”. Null means no numeric amount was returned; it does not necessarily prove that no pending allocation record exists. If the UI is scrolled, capture separate screenshots rather than cropping out warnings or status labels needed to understand the values.
