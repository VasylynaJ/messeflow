# MesseFlow — API Reference

**Status:** Reconstructed from current controllers and response DTOs. This describes the local/demo MVP API, not a versioned or production API contract. All examples use fictional, synthetic values. Unless noted otherwise, request and response bodies use JSON.

Base URL in local development: `http://localhost:8080/api`. Through Vite, the frontend calls `/api` on port `5173`, which proxies to the backend.

## Conventions

- Dates are ISO calendar dates: `YYYY-MM-DD`; timestamps are ISO-8601 instants. Monetary values are JSON decimal numbers, represented in Java as `BigDecimal`. Amounts are treated as EUR in the MVP; there is no currency field or conversion API.
- IDs in path parameters are generated database IDs. Workbook Exhibition ID is a catalogue code, resolved by import to the internal Exhibition ID.
- GET routes are reads. POST routes below are state-changing workflow actions unless they upload a workbook. PATCH modifies a permitted import preview row. No general financial-record create/update/delete API is exposed.
- The workflow endpoints are **unauthenticated**: the inspected application has no authentication or role checks. They are intended only for local/demo use. Do not expose them to untrusted users or a public network.

## Exhibition catalogue and health

| Method and path | Operation | Parameters / body | Response |
|---|---|---|---|
| `GET /api/health` | Read service health | None | `{ "status": "UP", "application": "MesseFlow" }` |
| `GET /api/exhibitions` | List supported exhibitions | None | `Exhibition[]` |
| `GET /api/exhibitions/{id}` | Read one exhibition | Path `id: long` | `Exhibition` |

Example Exhibition response (the current DTO exposes no event dates or venue):

```json
{
  "id": 2,
  "name": "Demo Exhibition A",
  "code": "DEMO-A",
  "demoExhibition": true,
  "financialDataSynthetic": true
}
```

## Revenue

| Method and path | Operation | Parameters / body | Response |
|---|---|---|---|
| `GET /api/exhibitions/{exhibitionId}/revenue` | List an exhibition's Revenue | Path `exhibitionId: long` | `RevenueRecord[]` |
| `GET /api/revenue/{revenueId}` | Read one Revenue record | Path `revenueId: long` | `RevenueRecord` |
| `GET /api/exhibitions/{exhibitionId}/revenue/summary` | Period summary | Required query `periodStart`, `periodEnd` (`YYYY-MM-DD`) | `RevenueSummary` |
| `POST /api/revenue/{revenueId}/confirm` | Confirm eligible Revenue with evidence | JSON `{"evidenceReferenceOrDescription":"..."}` | Updated `RevenueRecord` |
| `POST /api/revenue/{revenueId}/confirm-closed-period-adjustment` | Confirm eligible closed-period Refund/Correction path | Same evidence body | Updated `RevenueRecord` |

Evidence must be nonblank and at most 2,000 characters. These POST routes perform financial state transitions; they are separate from import-batch confirmation.

## Operating Expenses and allocations

| Method and path | Operation | Parameters / body | Response |
|---|---|---|---|
| `GET /api/exhibitions/{exhibitionId}/expenses` | List exhibition expenses | Path `exhibitionId: long` | `ExpenseRecord[]` |
| `GET /api/expenses/{expenseId}` | Read one expense | Path `expenseId: long` | `ExpenseRecord` |
| `GET /api/exhibitions/{exhibitionId}/expenses/summary` | Period expense summary | Required query `periodStart`, `periodEnd` | `ExpenseSummary` |
| `GET /api/expenses/{expenseId}/allocations` | Read shared-allocation revisions | Path `expenseId: long` | `Allocation[]` |
| `GET /api/expenses/{expenseId}/period-allocations` | Read period-allocation revisions | Path `expenseId: long` | `PeriodDistribution[]` |
| `GET /api/exhibitions/{exhibitionId}/expenses/shared-allocations` | Read shared allocations relevant to an exhibition | Path `exhibitionId: long` | `Allocation[]` (portions filtered to that exhibition) |
| `POST /api/expenses/{expenseId}/confirm` | Confirm expense with evidence | `{"evidenceReferenceOrDescription":"..."}` | Updated `ExpenseRecord` |
| `POST /api/expenses/{expenseId}/allocations` | Propose shared allocation revision | `{"driver":"EXHIBITION_AREA","portions":[{"exhibitionId":2,"driverValue":1200.0}]}` | `Allocation` |
| `POST /api/expense-allocations/{allocationId}/confirm` | Confirm a proposal | No body | Updated `Allocation` |
| `POST /api/expense-allocations/{allocationId}/reject` | Reject a proposal | No body | Updated `Allocation` |

Allocation driver enum values: `EXHIBITION_AREA`, `ACTUAL_USAGE`, `TIME`, `PARTICIPANTS`. Proposal portions contain `exhibitionId` and `driverValue`; actual allocation amounts and reconciliation are computed/validated by the existing service. No public period-allocation proposal/confirm/reject routes are present, although period-allocation history is readable.

## Financial Plans

| Method and path | Operation | Parameters / body | Response |
|---|---|---|---|
| `GET /api/exhibitions/{exhibitionId}/financial-plans` | List plans | Path `exhibitionId: long` | `FinancialPlan[]` |
| `GET /api/financial-plans/{planDatabaseId}` | Read one plan | Path `planDatabaseId: long` | `FinancialPlan` |
| `GET /api/exhibitions/{exhibitionId}/financial-plans/resolution` | Resolve matching approved plans | Required `periodStart`, `periodEnd`; optional `selectedPlanId` | `PlanResolution` |
| `POST /api/financial-plans/{planDatabaseId}/approve` | Approve a Draft plan | No body | Updated `FinancialPlan` |

Only Approved plans with exact matching Exhibition ID and period boundaries are analytics candidates. Multiple matches remain ambiguous unless the caller supplies a matching `selectedPlanId`. Approval is a state-changing Draft-to-Approved operation; repeated/invalid transitions can conflict.

## Excel Import

| Method and path | Operation | Parameters / body | Response |
|---|---|---|---|
| `POST /api/imports` | Upload and preview workbook | `multipart/form-data`, part `file` (`.xlsx`) | `ImportBatch` |
| `GET /api/imports/{importId}` | Read batch/history summary | Path `importId: long` | `ImportBatch` |
| `GET /api/imports/{importId}/preview` | Read preview rows | Path `importId: long` | `ImportRow[]` |
| `PATCH /api/imports/{importId}/rows/{rowId}` | Correct supported fields on an editable row | JSON object keyed by workbook column names | Updated `ImportRow` |
| `POST /api/imports/{importId}/rows/{rowId}/exclude` | Exclude an eligible row | No body | Updated `ImportRow` |
| `POST /api/imports/{importId}/confirm` | Confirm selected valid preview rows | `{"selectedRowIds":[101,102]}` | Updated `ImportBatch` |
| `POST /api/imports/{importId}/cancel` | Cancel an open preview batch | No body | Updated `ImportBatch` |

Workbook requirements are defined by the importer: exactly four sheets named `Exhibition`, `Revenue`, `Operating Expenses`, `Financial Plan`. Required header columns are:

- `Exhibition`: `Exhibition ID`, `Exhibition Name` (one non-empty exhibition row).
- `Revenue` and `Operating Expenses`: `Transaction ID`, `Transaction Type`, `Description`, `Category`, `Amount`, `Service Start Date`, `Service End Date`, `Customer`, `Partner`, `Supplier`, `Original Transaction ID`, `Correction Reason`, `Other Explanation`.
- `Financial Plan`: `Plan ID`, `Planned Revenue`, `Planned Operating Expenses`, `Plan Period Start`, `Plan Period End`.

Unknown columns may produce warnings; required headers and exact sheet names are enforced. Preview row statuses are `VALID`, `INVALID`, `DUPLICATE`, `CONFLICT`, `EXCLUDED`; import row types are `REVENUE`, `OPERATING_EXPENSE`, `FINANCIAL_PLAN`. Batch statuses are `PREVIEW_READY`, `CONFIRMED`, `CANCELLED`, `FAILED`. Corrections are restricted by service rules; the API does not expose unrestricted row or financial-record editing. Date values shown in preview fields are formatted `dd.MM.yyyy`; correction accepts both this display format and ISO `YYYY-MM-DD`, and normalizes stored dates as ISO. Workbook dates are expected as Excel date cells.

Batch confirmation is not financial confirmation: imported Revenue and OPEX enter pending confirmation, and imported Financial Plans enter Draft. A batch response may include persisted record IDs through preview rows.

## Analytics

| Method and path | Operation | Parameters / body | Response |
|---|---|---|---|
| `GET /api/exhibitions/{exhibitionId}/analytics` | Calculate exhibition analytics | Optional `periodStart`, `periodEnd`, `periodType`, `selectedPlanId` | `FinancialAnalytics` |
| `POST /api/analytics/exhibitions/comparison` | Compare multiple exhibition-periods | JSON `ExhibitionComparisonRequest` | `ExhibitionComparison` |

If both dates are omitted, a monthly request defaults to the previous full calendar month in `Europe/Berlin`; supplying only one date is a `400`. For non-month types both dates are required. Supported period types in the service are `MONTH`, `QUARTER`, `FULL_EXHIBITION_PERIOD`; supplied dates are not automatically normalized to the named calendar boundary. Comparison body:

```json
{
  "exhibitions": [
    {"exhibitionId": 2, "periodStart": "2027-03-01", "periodEnd": "2027-03-31", "periodType": "MONTH"},
    {"exhibitionId": 3, "periodStart": "2027-03-01", "periodEnd": "2027-03-31", "periodType": "MONTH"}
  ],
  "selectedPlanIds": {"2": 12}
}
```

Illustrative single-exhibition response shape for the **historical baseline scenario before pending expenses were introduced** (values are synthetic examples only; this is not the current complete Analytics result):

```json
{
  "exhibitionId": 2,
  "exhibitionCode": "DEMO-A",
  "exhibitionName": "Demo Exhibition A",
  "financialDataSynthetic": true,
  "periodStart": "2027-03-01",
  "periodEnd": "2027-03-31",
  "periodDurationDays": 31,
  "periodType": "MONTH",
  "revenue": {"value": 73250.00, "pendingConfirmationValue": null, "pendingAllocationValue": null, "completeness": "COMPLETE", "message": null},
  "operatingExpenses": {"value": 40050.00, "pendingConfirmationValue": null, "pendingAllocationValue": null, "completeness": "COMPLETE", "message": null},
  "operatingProfit": {"value": 33200.00, "pendingConfirmationValue": null, "pendingAllocationValue": null, "completeness": "COMPLETE", "message": null},
  "approvedPlan": null,
  "financialPlanAchievement": {"status": "NO_DATA", "percentage": null, "absoluteVariance": null, "actualOperatingProfit": null, "plannedOperatingProfit": null, "candidatePlans": [], "periodMismatchedPlans": [], "selectedPlanId": null, "message": "Example only"},
  "plannedVsActualRevenue": null,
  "plannedVsActualOperatingExpenses": null,
  "plannedVsActualOperatingProfit": null,
  "deviationAnalysis": null,
  "financiallyComparable": true,
  "warnings": []
}
```

The illustrative response's three actual metrics are `COMPLETE`, so its `financiallyComparable` flag is `true` under the inspected service rule. For one exhibition the flag is true when Revenue, OPEX and Operating Profit are all complete. Multi-exhibition comparison additionally requires matching period types and exact date boundaries, matching complete metric coverage across exhibitions, and matching plan-achievement statuses. The actual DTO serializes plan/measure objects when present; `null` values and completeness/status fields are meaningful and must not be converted to zero. `DataCompleteness` values are `COMPLETE`, `INCOMPLETE`, `INSUFFICIENT_DATA`. Comparison returns per-exhibition analytics, combined metrics with `complete`, status, included IDs, excluded exhibitions and completeness by exhibition, plus warnings, `financiallyComparable` and `allFinancialDataSynthetic`.

### Current verified Demo A OPEX state (March 2027)

The current synthetic database state differs from the baseline example above. `GET /api/exhibitions/2/expenses/summary?periodStart=2027-03-01&periodEnd=2027-03-31` returned:

```json
{
  "exhibitionId": 2,
  "periodStart": "2027-03-01",
  "periodEnd": "2027-03-31",
  "confirmedExpenses": 40050.00,
  "pendingConfirmationExpenses": 1200.00,
  "pendingAllocationExpenses": 800.00,
  "incomplete": true
}
```

Expense 78 (€1,200) and expense 79 (€800) are synthetic and `PENDING_CONFIRMATION`. The latest shared allocation for expense 79 is ID 28, revision 3, `PROPOSED`, with an €800 portion for exhibition 2 (`DEMO-A`); `confirmedAt` is null. The source expense is also unconfirmed. Allocation summaries use the latest revision by revision number; a later pending-allocation revision supersedes older proposals in current calculations, while older revisions remain available in history. A null pending amount means no numeric amount was returned by that summary; it does not necessarily establish that no pending allocation record exists.

The live analytics response for this state returned Revenue €73,250 `COMPLETE`, OPEX €40,050 with €1,200 pending confirmation and €800 pending allocation `INCOMPLETE`, Operating Profit `INCOMPLETE` with a null value, and Financial Plan Achievement `ACTUAL_INCOMPLETE` with a null percentage. Consequently `financiallyComparable` is `false`. The historical baseline Operating Profit (€33,200) and 94.86% achievement must not be represented as current values.

For clarity, the historical baseline scenario had planned Revenue €80,000, planned OPEX €45,000, planned Operating Profit €35,000 and Operating Profit variance −€1,800, producing 94.86% achievement. Those figures describe the pre-pending historical state only.

## Response structures

These are field lists from the current Java response records; nullable fields may be `null`.

- **RevenueRecord:** `id`, `exhibitionId`, `exhibitionCode`, `transactionId`, `transactionType`, `description`, `category`, `amount`, `serviceStartDate`, `serviceEndDate`, `customer`, `partner`, `supplier`, `originalTransactionId`, `originalRevenueId`, `correctionReason`, `otherExplanation`, `evidenceReferenceOrDescription`, `status`, `financialDataSynthetic`, `createdAt`, `confirmedAt`.
- **RevenueSummary:** `exhibitionId`, `periodStart`, `periodEnd`, `confirmedRevenue`, `pendingRevenue`, `incomplete`.
- **ExpenseRecord:** same transaction/date/counterparty/evidence pattern as Revenue, with `originalExpenseId` and `category` as returned by the expense DTO.
- **ExpenseSummary:** `exhibitionId`, `periodStart`, `periodEnd`, `confirmedExpenses`, `pendingConfirmationExpenses`, `pendingAllocationExpenses`, `incomplete`.
- **FinancialPlan:** `id`, `exhibitionId`, `exhibitionCode`, `planId`, `plannedRevenue`, `plannedOperatingExpenses`, `plannedOperatingProfit`, `planPeriodStart`, `planPeriodEnd`, `status`, `financialDataSynthetic`, `createdAt`, `approvedAt`.
- **ImportBatch:** `id`, `exhibitionId`, `exhibitionCode`, `filename`, `status`, `uploadedAt`, `confirmedAt`, `failureDetails`, `warnings`, `rowCounts`.
- **ImportRow:** `id`, `sourceRowNumber`, `type`, `status`, `persistedRecordId`, `fields`, `errors`.
- **Allocation:** `id`, `expenseId`, `revision`, `driver`, `status`, `createdAt`, `confirmedAt`, `portions[]`; each portion has `exhibitionId`, `exhibitionCode`, `driverValue`, `allocatedAmount`.
- **PeriodDistribution:** `id`, `expenseId`, `revision`, `calculationBasis`, `status`, `createdAt`, `confirmedAt`, `portions[]`; each portion has `periodStart`, `periodEnd`, `actualUseValue`, `allocatedAmount`.
- **PlanResolution:** `exhibitionId`, `periodStart`, `periodEnd`, `resolution`, `matchingApprovedPlans`, `periodMismatchedApprovedPlans`, `selectedPlan`, `financialPlanAchievementBlocked`, `reason`.
- **FinancialAnalytics:** `exhibitionId`, `exhibitionCode`, `exhibitionName`, `financialDataSynthetic`, period fields, `revenue`, `operatingExpenses`, `operatingProfit`, `approvedPlan`, `financialPlanAchievement`, three planned-vs-actual measures, `deviationAnalysis`, `financiallyComparable`, `warnings`.

Status and validation notes:

- Revenue transaction statuses are `PENDING_CONFIRMATION`, `CONFIRMED_ELIGIBLE`, `PENDING_CLOSED_PERIOD_REVIEW`; Expense statuses are `PENDING_CONFIRMATION`, `CONFIRMED_ELIGIBLE`, `PENDING_ALLOCATION`, `PENDING_CLOSED_PERIOD_REVIEW`. Revenue/Expense transaction types are `Standard`, `Refund`, `Correction`, `Other`. Only eligible confirmed data contributes to confirmed analytics. Plan statuses are `Draft` and `Approved`; allocation statuses include `PROPOSED`, `PENDING_ALLOCATION`, `CONFIRMED`, `REJECTED`.
- Revenue and OPEX require transaction identity, type, description, category, amount and service start/end dates. Service end cannot precede start. Amounts permit at most two decimals; ordinary Standard/Other amounts must be positive, while Refund/Correction amounts cannot be zero and must reference an existing transaction in the same exhibition with a correction reason. `Other` types/categories require an explanation. Transaction IDs are unique per exhibition.
- Financial Plan plan ID, nonnegative planned Revenue/OPEX and both ordered period dates are required. Planned Operating Profit is derived by the backend. Plan ID is unique within its exhibition.
- Period summary and plan-resolution endpoints require both dates, with end not before start. Analytics requires date boundaries together; with both omitted it defaults as described above. Comparison requires a nonempty exhibition request list with exhibition ID, start/end and period type per entry.
- Confirmation evidence is required and limited to 2,000 characters for Revenue and OPEX confirmation endpoints. Invalid state transitions return conflict responses; missing entities return not found.

## Validation and error responses

Handled errors use this JSON shape:

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "The requested state transition is not valid",
  "fieldErrors": {}
}
```

Common outcomes: `400 Bad Request` for malformed bodies, invalid parameters and validation failures; `404 Not Found` for missing exhibition/financial/import resources; `409 Conflict` for invalid/repeated transitions, duplicate or persistence conflicts. Validation may include `fieldErrors` keyed by field; import workflow errors include a `code` entry in `fieldErrors`. The exact message and field set depend on the failing domain rule. Some exceptional framework failures are not explicitly normalized by the inspected handler, so the common body is guaranteed only for its declared handlers.

## Contract limitations observed

- The API does not expose create/update/delete endpoints for normal financial records, and it does not expose exhibition catalogue writes.
- Period-allocation history is available, but proposal/confirmation/rejection operations for period allocation are not exposed by a controller.
- Workflow routes, including confirmations, allocation decisions and plan approval, are unauthenticated.
- The frontend displays backend-fed analytics and charts; it does not implement financial KPI calculations. The Operating Expenses page labels a null pending amount “No pending amount”; null only means that no numeric amount was returned, not that no pending allocation record exists.
- API contract versioning and OpenAPI/Swagger documentation are not present in the inspected project files.
- Import preview displays dates as `dd.MM.yyyy`; correction accepts both this display format and ISO `YYYY-MM-DD` and normalizes the stored value.
