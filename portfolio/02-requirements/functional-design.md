# MesseFlow — Functional Design (Portfolio Reconstruction)

**Document status:** Reconstructed from the current implementation and available project decisions; not the recovered approved Functional Design.

## 1. Source boundaries

The workspace has no original Functional Design, approved BRD, User Story inventory, KPI Dictionary or PO Decision Register. This document describes the working application's observable functional behavior and separately notes established project decisions. It does not recreate missing approved wording or assign historical BR/US IDs.

## 2. System context

- **Frontend:** React and TypeScript application with Dashboard, Exhibitions, Revenue, Operating Expenses, Financial Plans, Excel Import and Analytics pages.
- **Backend:** Java 17 Spring Boot REST application. Controllers delegate to module services; DTOs are returned instead of exposing JPA entities.
- **Persistence:** PostgreSQL through Spring Data JPA. Local configuration uses Hibernate `ddl-auto: update`.
- **Workbook parser:** Apache POI reads the currently supported `.xlsx` workbook mapping.
- **Identity boundary:** the Exhibition database ID is used for internal financial relationships. The stable Exhibition code is used for workbook identification.

## 3. Functional modules

### 3.1 Exhibition catalogue

**Established project decisions:** exactly three supported entries; ITB Berlin retains ID 1; generated database identity and technical code are stable; event dates are not required; synthetic classification is explicit; public catalogue deletion is not exposed.

**Observed behavior:** the API exposes `GET /api/exhibitions` and `GET /api/exhibitions/{id}`. There are no public POST, PUT, PATCH or DELETE catalogue routes. The application initializer adds/backfills the supported catalogue definitions while refusing to replace conflicting identities or names.

### 3.2 Revenue

**Read operations:** list records by Exhibition, retrieve one record, and summarize by `periodStart` and `periodEnd`.

**Confirmation:** `POST /api/revenue/{revenueId}/confirm` accepts `evidenceReferenceOrDescription`. A separate closed-period adjustment endpoint handles Refund/Correction records pending closed-period review. The domain service rejects invalid/repeated transitions.

**Observed validation and calculation behavior:**

- Transaction types: Standard, Refund, Correction and Other.
- Transaction ID is required and unique within an Exhibition after normalization; it is not editable in import correction.
- Description, category, amount and both service dates are required. Customer, Partner and Supplier are separate optional fields.
- Amount precision is at most two decimal places. Standard and Other values must be positive. Refund and Correction values may be negative but cannot be zero.
- Refund/Correction require an existing original transaction in the same Exhibition and a nonblank correction reason.
- Service end date cannot precede service start date. Closed-period review applies to adjustments through the separate transition.
- A service interval must be contained in the selected reporting period to contribute to the confirmed summary. Overlapping incomplete or pending data can make the period incomplete; it is not silently treated as a final total.

Financial records do not have ordinary public creation, edit or deletion routes. Imported data is created through the shared import service.

### 3.3 Operating Expenses and shared allocation

**Read operations:** list by Exhibition, retrieve a record, summarize by date range, read allocation revisions, read period-allocation history and read shared allocations for an Exhibition.

**Financial confirmation:** `POST /api/expenses/{expenseId}/confirm` requires evidence and is allowed only for supported pending states. Confirmed OPEX without required eligible allocation remains excluded from the final total.

**Shared allocation operations:** a proposal is submitted to `POST /api/expenses/{expenseId}/allocations`; a proposal is confirmed or rejected using `/api/expense-allocations/{allocationId}/confirm` or `/reject`. The domain service validates driver/portion inputs, reconciliation and eligibility; confirmed revisions are preserved. No allocation formula is duplicated in the frontend.

**Observed validation:** transaction types, amounts, service dates, categories, Customer/Partner/Supplier fields, adjustment references and “Other” explanations are validated in the OPEX domain service. Ordinary Standard/Other amounts must be positive; Refund/Correction values cannot be zero and may be negative. Service end cannot precede service start.

**Boundary:** period-allocation revision history can be read, but the controller exposes no period-allocation proposal/confirmation/rejection operations. Do not imply this management workflow is complete.

**Revision precedence:** allocation history is retained, and the highest revision number is used as the current allocation state for summaries. A newer pending-allocation revision supersedes an older proposal for current calculations; prior revisions remain historical. Summary pending fields are nullable: null means no numeric pending amount was returned, not necessarily that no pending allocation record exists. The Operating Expenses UI labels null pending fields “No pending amount”; this is a display of the null value, not a stronger statement about allocation history.

### 3.4 Financial Plans

**Read operations:** list plans by Exhibition, retrieve a plan, and resolve plans matching an Exhibition and requested period.

**Import/approval:** imported plans begin in Draft. `POST /api/financial-plans/{planDatabaseId}/approve` exposes the Draft-to-Approved transition; repeated or invalid approval is rejected. There are no public create, edit or delete routes.

**Observed validation:** Plan ID is required and length-limited; planned Revenue and OPEX are required, nonnegative and limited to two decimal places; plan period dates are required and ordered; Plan ID is unique within an Exhibition.

Only matching Approved plans are analytics candidates. If multiple Approved plans match, resolution is AMBIGUOUS until the caller supplies a matching plan ID. The backend does not silently select one.

### 3.5 Excel Import

**Supported file and workbook:** nonempty `.xlsx` files with exactly four named sheets:

| Sheet | Required headers observed in importer |
|---|---|
| Exhibition | Exhibition ID, Exhibition Name |
| Revenue | Transaction ID, Transaction Type, Description, Category, Amount, Service Start Date, Service End Date, Customer, Partner, Supplier, Original Transaction ID, Correction Reason, Other Explanation |
| Operating Expenses | Same financial transaction headers as Revenue |
| Financial Plan | Plan ID, Planned Revenue, Planned Operating Expenses, Plan Period Start, Plan Period End |

The Exhibition sheet must contain exactly one nonempty row. Its Exhibition ID must match a supported catalogue code and its name must match that catalogue entry. The importer validates workbook-native date/number cells and reports invalid values at row level.

**Workflow:** upload creates a batch and preview rows. Rows can be `VALID`, `INVALID`, `DUPLICATE`, `CONFLICT` or `EXCLUDED`; batches can be `PREVIEW_READY`, `CONFIRMED`, `CANCELLED` or `FAILED`. The exact row and batch statuses are implementation values.

- Only Invalid rows can be corrected. The current allowlist is Description, Category, Amount, Service Start Date, Service End Date, Customer, Partner, Supplier and Correction Reason; the importer enforces JSON types and revalidates/reclassifies affected rows.
- A preview row can be explicitly excluded; it is marked `EXCLUDED` and excluded rows do not participate in duplicate grouping.
- Confirmation selects valid rows only, rejects empty/repeated/invalid selections and creates records without overwriting existing data.
- Batch confirmation does not make Revenue or OPEX financially confirmed. Those records start `PENDING_CONFIRMATION`; Financial Plans start `DRAFT`.
- Cancellation is available for a mutable preview-ready batch. Closed batches cannot be edited or canceled.
- Corrections accept ISO date input and the preview's `dd.MM.yyyy` date representation; stored dates are normalized to ISO.
- Synthetic status is inherited from the Exhibition and cannot be changed through the workbook.

### 3.6 Financial analytics

**Single Exhibition endpoint:** `GET /api/exhibitions/{exhibitionId}/analytics` accepts `periodStart`, `periodEnd`, `periodType` and optional `selectedPlanId`. Supported period types in the service are `MONTH`, `QUARTER` and `FULL_EXHIBITION_PERIOD`. Explicit date boundaries are required for non-month periods; if dates are omitted for a monthly request, the controller defaults to the previous full month.

**Comparison endpoint:** `POST /api/analytics/exhibitions/comparison` accepts exhibition-period selections and optional selected plan IDs. The response includes per-Exhibition metrics, combined values where supported, completeness/comparability warnings and exclusions.

**Observed calculation behavior:**

- Revenue and OPEX use domain period summaries and confirmed-eligible records; pending values are separate.
- Incomplete or unavailable data is not coerced to zero.
- Operating Profit is Revenue minus OPEX only when both inputs are complete.
- Plan achievement uses actual Operating Profit and a resolved matching Approved plan. A positive planned Operating Profit permits percentage achievement; zero or negative planned Operating Profit yields absolute variance rather than percentage.
- Planned-versus-actual and deviation measures are returned by the backend; the frontend displays them.
- Exhibition boundaries and synthetic-data indicators are preserved. Comparison responses can warn when periods differ or completeness is not comparable.

These are source-code observations, not verified against a recovered approved KPI Dictionary.

**Demo state distinction:** the historical baseline before pending expenses had €73,250 Revenue, €40,050 confirmed OPEX, €33,200 Operating Profit and 94.86% Financial Plan Achievement against a €35,000 planned Operating Profit. In the current synthetic workflow state, confirmed OPEX remains €40,050 with €1,200 pending confirmation and €800 pending allocation; the March summary is incomplete, so Operating Profit and achievement are unavailable/incomplete. The baseline values are not current complete analytics results.

### 3.7 Dashboard

The Dashboard loads the catalogue and uses the selected Exhibition plus the shared last-used Analytics configuration where it applies. It requests analytics from the backend, displays KPI completeness/pending information and preserves plan selection only when relevant to the selected Exhibition. It does not use mock financial KPI values.

## 4. Cross-cutting validation and error behavior

- Invalid field/input or malformed request: HTTP 400 with `status`, `error`, `message` and `fieldErrors` in the shared API error DTO where handled by the global exception advice.
- Missing catalogue, Revenue, OPEX, plan, import or allocation record: HTTP 404.
- Duplicate data and invalid/repeated state transition: HTTP 409 where represented by conflict exceptions or database integrity conflict.
- Import validation failures are also represented as failed batch/row states with warnings or row errors, depending on where validation occurs.
- Pending and incomplete records remain visible through their statuses and summary completeness fields; they are not silently promoted to confirmed.
- Workflow APIs currently have no authentication or role checks. This is a documented local/demo limitation, not an authorization design.

## 5. Main endpoint inventory

| Capability | Implemented route examples |
|---|---|
| Health | `GET /api/health` |
| Exhibition catalogue | `GET /api/exhibitions`, `GET /api/exhibitions/{id}` |
| Revenue | `GET /api/exhibitions/{id}/revenue`, `GET /api/revenue/{id}`, `GET /api/exhibitions/{id}/revenue/summary`, `POST /api/revenue/{id}/confirm` |
| OPEX | `GET /api/exhibitions/{id}/expenses`, `GET /api/expenses/{id}`, `GET /api/exhibitions/{id}/expenses/summary`, `POST /api/expenses/{id}/confirm` |
| Shared OPEX allocation | `POST /api/expenses/{id}/allocations`, `POST /api/expense-allocations/{id}/confirm`, `POST /api/expense-allocations/{id}/reject` |
| Financial Plans | `GET /api/exhibitions/{id}/financial-plans`, `GET /api/exhibitions/{id}/financial-plans/resolution`, `POST /api/financial-plans/{id}/approve` |
| Import | `POST /api/imports`, batch/preview GETs, row PATCH/exclude POST, batch confirm/cancel POST |
| Analytics | `GET /api/exhibitions/{id}/analytics`, `POST /api/analytics/exhibitions/comparison` |

The endpoint inventory is illustrative, not an exhaustive generated API reference. Controller mappings remain the source for exact route contracts.

## 6. Out-of-scope functionality

- Authentication, user/role administration and authorization enforcement.
- Public direct CRUD for financial records or Exhibition catalogue administration.
- Period-allocation management endpoints.
- Additional workbook layouts, automatic correction, overwrite of existing records or template generation.
- Frontend financial calculations. The Analytics page displays backend-provided metrics and uses those values in its charts; it does not calculate the financial KPIs itself.
- Production schema migration framework and production deployment controls.

## 7. Traceability and decisions requiring source recovery

The original BR-01–BR-33 and US-01–US-39 inventories were not found in the accessible workspace. Their identifiers are not assigned to the sections above. The original approved PO Decision Register should be recovered before declaring these reconstructed behaviors formally approved or completing historical traceability.
