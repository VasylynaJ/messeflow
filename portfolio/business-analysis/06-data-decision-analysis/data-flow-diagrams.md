# MesseFlow — Data Flow Diagrams

**Status:** Reconstructed DFD-style diagrams of current local/demo behavior. Mermaid flowcharts use entity/process/store conventions; they do not claim formal DFD notation certification. Demo financial records are synthetic. No external accounting, ERP, bank, identity provider or Messe Berlin system is connected.

Notation: rectangles represent external entities/inputs or outputs, rounded nodes are processes, cylinders are data stores.

## DFD 1 — Excel import

```mermaid
flowchart LR
  Workbook[("User-selected .xlsx workbook")]
  Preparer[Workbook preparer<br/>assumed actor]
  Catalogue[(Exhibition catalogue)]
  P1(Upload and parse supported sheets)
  P2(Validate rows and classify preview)
  P3(Correct allowed fields or exclude rows)
  P4(Confirm selected valid rows or cancel)
  Batch[(ImportBatch and ImportRow)]
  Finance[(Revenue, OperatingExpense, FinancialPlan)]
  Result[Batch status, row errors, created IDs]
  Preparer -->|selects| Workbook
  Workbook --> P1
  P1 --> P2
  Catalogue -->|code and name lookup| P2
  P2 -->|preview state| Batch
  P2 -->|preview results| Result
  Preparer -->|supported correction/exclusion| P3
  Batch --> P3
  P3 -->|updated row validation| Batch
  Preparer -->|batch decision| P4
  Batch --> P4
  P4 -->|selected valid rows only| Finance
  P4 -->|batch result| Result
```

Supported workbook sheets: Exhibition, Revenue, Operating Expenses, Financial Plan. Batch confirmation does not financially confirm imported Revenue/OPEX; plans start Draft.

## DFD 2 — Financial confirmation

```mermaid
flowchart LR
  Reviewer[Financial reviewer<br/>assumed task role]
  Request[Record ID and evidence reference/description]
  P1(Load record and validate current state)
  P2(Apply Revenue or OPEX confirmation transition)
  Revenue[(Revenue records)]
  Expense[(OperatingExpense records)]
  Allocation[(Allocation revision/portion stores)]
  P3(Re-evaluate period and allocation eligibility)
  Summary[Updated record state and summary/API response]
  Reviewer --> Request
  Request --> P1
  Revenue --> P1
  Expense --> P1
  P1 -->|eligible state| P2
  P1 -->|invalid, missing or repeated state| Summary
  P2 --> Revenue
  P2 --> Expense
  Revenue --> P3
  Expense --> P3
  Allocation --> P3
  P3 --> Summary
```

Revenue and OPEX transitions require evidence under supported routes. Expense confirmation does not confirm allocation. Current endpoints are unauthenticated.

## DFD 3 — Shared expense allocation

```mermaid
flowchart LR
  Proposer[Allocation proposer/reviewer<br/>assumed task role]
  Inputs[Expense ID, driver, destination IDs and driver values]
  Expense[(OperatingExpense)]
  Exhibitions[(Exhibition catalogue)]
  P1(Validate source expense, driver and destinations)
  P2(Calculate portions or mark pending allocation)
  Revisions[(ExpenseAllocation revisions)]
  Portions[(ExpenseAllocationPortion rows)]
  P3(Confirm or reject eligible latest proposal)
  Result[Revision status, portions and API response]
  Proposer --> Inputs
  Inputs --> P1
  Expense --> P1
  Exhibitions --> P1
  P1 -->|valid| P2
  P1 -->|invalid| Result
  P2 --> Revisions
  P2 --> Portions
  Revisions -->|latest revision state| P3
  Expense -->|confirmation eligibility| P3
  Proposer -->|decision request| P3
  P3 --> Revisions
  Revisions --> Result
  Portions --> Result
```

Earlier revisions remain historical. Latest revision controls current summary state; a pending/null latest revision does not fall back to an older proposal. Period-allocation decision operations are not publicly exposed.

## DFD 4 — Financial analytics

```mermaid
flowchart LR
  User[Event Manager<br/>target-user assumption]
  Request[Exhibition ID, period boundaries/type, optional selected plan ID]
  Revenue[(Revenue records)]
  Expenses[(OperatingExpense and allocation stores)]
  Plans[(FinancialPlan records)]
  P1(Load domain period summaries)
  P2(Resolve matching Approved plan)
  P3(Calculate KPI and completeness states)
  P4(Build comparison warnings/exclusions if requested)
  Response[Backend analytics DTO]
  UI[Dashboard, Analytics page and backend-fed charts]
  User --> Request
  Request --> P1
  Revenue --> P1
  Expenses --> P1
  Plans --> P2
  Request --> P2
  P1 --> P3
  P2 --> P3
  P3 --> P4
  P4 --> Response
  Response --> UI
  UI --> User
```

Backend services calculate financial measures. The frontend displays returned metrics/charts and does not calculate financial KPIs. Pending values remain separate; null/incomplete values are not treated as zero.
