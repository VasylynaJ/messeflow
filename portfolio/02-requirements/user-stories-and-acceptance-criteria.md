# MesseFlow — User Stories and Acceptance Criteria (Portfolio Reconstruction)

**Document status:** Reconstructed portfolio version; not the recovered approved User Story inventory.

## Traceability note

The accessible workspace does not contain the original stories or an identifier-to-story mapping for US-01–US-39. Those IDs are intentionally not reassigned. The stories below are organized by observable MVP capability and available project decisions; they must not be presented as the exact approved historical US inventory. Given/When/Then criteria describe the current prototype unless explicitly marked as a project decision.

## Exhibition catalogue

### View the supported exhibition catalogue

As an Event Manager, I want to view the supported Exhibition catalogue so that I can select the event context for financial review.

- **Given** the catalogue API is available, **when** I open the Exhibitions page, **then** the page shows the returned Exhibition names, codes and available classifications without inventing missing optional data.
- **Given** the catalogue is loading, unavailable or empty, **when** the page renders, **then** it shows a loading, error or empty state respectively.

### Preserve Exhibition identity and synthetic classification

As a portfolio reviewer, I want internal financial relationships to use the stable Exhibition identity and demo financials to remain labeled synthetic.

- **Given** an Exhibition is selected for import, **when** its records are stored, **then** internal relationships use its generated database ID and the workbook's catalogue code is resolved to that Exhibition.
- **Given** financial records are created for an Exhibition marked synthetic, **when** they are returned by the API, **then** the synthetic classification is inherited and is not overridden by workbook input.
- **Given** the MVP catalogue is initialized, **when** ITB Berlin ID 1 already exists, **then** its identity is preserved and conflicting catalogue data is not silently overwritten.

## Revenue

### Review Revenue for an Exhibition and period

As an Event Manager, I want to view Revenue records and a selected period summary so that I can review transaction details and confirmed versus pending amounts.

- **Given** an Exhibition is selected, **when** Revenue data loads, **then** the table is scoped to that Exhibition and shows the fields supplied by the API.
- **Given** a reporting period is supplied, **when** its summary is returned, **then** confirmed eligible Revenue is separate from pending Revenue and incomplete periods are identified.
- **Given** a record is not confirmed or its service interval is not fully within the period, **when** a final summary is calculated, **then** it is not silently included as a complete confirmed amount.

### Confirm eligible Revenue with evidence

As an Event Manager, I want to confirm eligible pending Revenue with a supporting evidence reference so that only reviewed data contributes to confirmed actuals.

- **Given** Revenue is pending confirmation, **when** I submit nonblank evidence, **then** the confirmation transition can succeed and the returned status reflects confirmation.
- **Given** evidence is blank, the record does not exist or the status is not eligible, **when** I confirm it, **then** the API returns a validation, not-found or conflict response and does not apply an invalid transition.
- **Given** a record is already confirmed, **when** I repeat confirmation, **then** the API rejects the repeated transition.

### Validate Revenue transaction types and amounts

As an Event Manager importing Revenue, I want transaction type and amount rules validated so that adjustments remain distinguishable from ordinary Revenue.

- **Given** a Standard or Other Revenue row, **when** its amount is zero or negative, **then** validation rejects it.
- **Given** a Refund or Correction row, **when** its amount is zero, **then** validation rejects it; **when** it has a nonzero negative amount, **then** the amount is permitted subject to the other validations.
- **Given** a Refund or Correction row, **when** its original transaction is missing, is outside the same Exhibition, or its correction reason is blank, **then** validation rejects it.
- **Given** an unsupported transaction type, unknown category, excessive decimal precision or invalid service-date order, **when** validation runs, **then** the row is invalid and has a validation message.

### Review closed-period Revenue adjustments

As an Event Manager, I want closed-period Refunds and Corrections to use a distinct review transition so that ordinary confirmation rules are not silently applied to them.

- **Given** a Refund or Correction is pending closed-period review, **when** I use the dedicated adjustment confirmation with evidence, **then** the domain transition is applied if the record is eligible.
- **Given** the record is not a pending closed-period adjustment, **when** I call that transition, **then** the API rejects it as a conflict.

## Operating Expenses and shared allocation

### Review Operating Expenses and period totals

As an Event Manager, I want to review OPEX transactions, service dates and allocation status so that incomplete or pending costs are visible.

- **Given** an Exhibition and period are selected, **when** OPEX loads, **then** records are scoped to that Exhibition and period summary values distinguish confirmed, pending confirmation and pending allocation amounts where present.
- **Given** an OPEX service interval crosses the requested period boundary or its required allocation is unresolved, **when** the summary is calculated, **then** completeness is not represented as final and the amount is not silently treated as an eligible full-period total.

### Confirm an eligible Operating Expense with evidence

As an Event Manager, I want to confirm pending OPEX with evidence so that eligible costs can contribute to confirmed totals.

- **Given** an expense is pending confirmation and evidence is nonblank, **when** I confirm it, **then** the domain transition may move it to confirmed eligible.
- **Given** required allocation remains unresolved or the expense is in an ineligible state, **when** confirmation or final aggregation is attempted, **then** it does not become an eligible OPEX total through a bypass.
- **Given** the expense is already confirmed, **when** I repeat confirmation, **then** the API returns a conflict and leaves the record unchanged.

### Propose and decide a shared OPEX allocation

As an Event Manager, I want to submit explicit shared-cost allocation inputs and review a proposal so that shared costs can be allocated under the backend's driver and reconciliation rules.

- **Given** a shared expense and valid explicit driver/portion inputs, **when** I submit a proposal, **then** the allocation service validates the inputs and creates a retained revision.
- **Given** a proposal exists, **when** it is confirmed or rejected through its decision endpoint, **then** the decision state is returned and the revision remains in history.
- **Given** inputs fail domain validation or reconciliation, **when** I submit them, **then** the API rejects the proposal and does not treat the allocation as confirmed.
- **Given** an allocation is missing, pending or rejected, **when** final OPEX analytics is calculated, **then** that allocation is not silently included as confirmed.

### Understand period-allocation limitations

As a portfolio reviewer, I want period-allocation capability described accurately so that read access is not mistaken for full allocation management.

- **Given** period-allocation history exists, **when** the API is queried, **then** existing history can be read.
- **Given** a user needs to create or decide a period-allocation revision, **when** using the current public API, **then** that workflow is unavailable and is not represented as implemented in the UI or documentation.

## Financial Plans

### Review and resolve Financial Plans

As an Event Manager, I want to see plans and their status for an Exhibition and period so that I can understand which plan is eligible for analytics.

- **Given** a plan is imported, **when** it is persisted, **then** its initial status is Draft.
- **Given** a plan is Draft, **when** a user invokes the current approval endpoint, **then** it can transition to Approved.
- **Given** a plan is not Draft, **when** approval is repeated or otherwise invalid, **then** the API returns a conflict.
- **Given** only one matching Approved plan exists, **when** analytics resolves the period, **then** that plan may be selected by the resolver.
- **Given** multiple matching Approved plans exist, **when** analytics is requested without explicit selection, **then** the response remains ambiguous and no plan is silently chosen.
- **Given** a selected plan does not match the Exhibition, period or Approved status, **when** resolution runs, **then** the request is rejected or the plan remains ineligible.

### Validate plan values and period

As an Event Manager importing a plan, I want the required values and period validated so that malformed plans are not approved or used in analytics.

- **Given** Plan ID, planned Revenue, planned OPEX or period boundaries are missing, **when** import validation runs, **then** the plan row is invalid.
- **Given** a planned amount is negative or has more than two decimal places, **when** it is validated, **then** it is rejected.
- **Given** Plan Period End precedes Plan Period Start, **when** it is validated, **then** the row is invalid.
- **Given** the same Plan ID already exists for the Exhibition, **when** the workbook is classified, **then** the existing plan is not overwritten.

## Excel Import

### Upload and preview a supported workbook

As an Event Manager, I want to upload a supported workbook and inspect a row-level preview so that I can review data before records are created.

- **Given** I upload a nonempty `.xlsx` file with exactly the supported four sheets, **when** parsing succeeds, **then** a preview-ready batch and its rows are available.
- **Given** the file is empty, unsupported or has a missing/extra sheet, **when** it is uploaded, **then** the batch reports failure details rather than silently importing data.
- **Given** the Exhibition code/name does not match a supported catalogue entry, **when** parsing runs, **then** the batch fails validation and does not associate rows with a different Exhibition.
- **Given** a row has missing required data, wrong cell type, unsupported category/type, invalid amount or invalid date range, **when** validation runs, **then** the row is shown as Invalid with details.

### Distinguish duplicate and conflict rows

As an Event Manager, I want duplicate and conflict rows distinguished so that I can resolve workbook issues without overwriting existing data.

- **Given** identical identifiers and identical data repeat within the workbook or already exist in the Exhibition, **when** rows are classified, **then** duplicate status is distinguishable from valid rows.
- **Given** an identifier exists with different data, **when** classification runs, **then** the row is marked Conflict and the existing record is not overwritten.
- **Given** two rows share an identifier but carry conflicting payloads, **when** they are classified, **then** the conflict is retained for review rather than silently choosing a row.

### Correct and exclude preview rows

As an Event Manager, I want to correct only supported invalid fields or exclude a row so that the preview can be revalidated without editing immutable identifiers.

- **Given** a row is Invalid and the batch is preview-ready, **when** I correct an allowlisted field using the expected JSON type, **then** the row is revalidated and duplicate/conflict classification is recalculated.
- **Given** a correction includes an unsupported field, a wrong value type or invalid data, **when** it is submitted, **then** the API returns an error or the row remains Invalid with a validation message.
- **Given** a correction attempts to change the immutable Exhibition or transaction identifier, **when** it is submitted, **then** the API rejects the field as not editable.
- **Given** a preview row is explicitly excluded, **when** exclusion succeeds, **then** it becomes Excluded and is not included in batch confirmation.
- **Given** a batch is no longer preview-ready, **when** a correction, exclusion or cancellation is attempted, **then** the operation is rejected.

### Confirm or cancel an import batch

As an Event Manager, I want to confirm selected Valid rows or cancel an open batch so that import persistence is explicit.

- **Given** a preview-ready batch has one or more selected Valid rows, **when** I confirm it, **then** the selected rows are imported, their created record IDs are returned where supplied, and the batch becomes Confirmed.
- **Given** the selection is empty, duplicated or includes a non-Valid row, **when** confirmation is attempted, **then** the API rejects the request without importing a partial unintended selection.
- **Given** batch confirmation succeeds for Revenue/OPEX rows, **when** I review those records, **then** they remain pending financial confirmation.
- **Given** batch confirmation succeeds for a Financial Plan, **when** I review that plan, **then** it remains Draft until separately approved.
- **Given** a batch is preview-ready, **when** I cancel it, **then** it becomes Cancelled and cannot be modified or confirmed.

## Analytics and Dashboard

### Save and reuse Analytics configurations (reconstructed portfolio addition)

As an Event Manager (target-user assumption), I want to save and reopen named Analytics configurations so that I can restore an exhibition, reporting period, optional selected plan and comparison selection without storing financial result snapshots.

This portfolio-local story is newly reconstructed from observed frontend behavior; it is not an original US-01–US-39 item or evidence of Product Owner approval. See AC-30–AC-33 and SRC-21.

### Review period analytics without overstating completeness

As an Event Manager, I want financial KPIs for an Exhibition and reporting period so that I can review confirmed performance and understand limitations in the data.

- **Given** confirmed eligible Revenue and OPEX are available and complete for a period, **when** analytics is requested, **then** the response contains Revenue, OPEX and Operating Profit.
- **Given** Revenue or OPEX is pending, missing, incomplete or period-spanning, **when** analytics is requested, **then** pending values remain separate and incomplete/unavailable metrics are not represented as zero or complete.
- **Given** either required actual input for Operating Profit is incomplete, **when** analytics is calculated, **then** Operating Profit is not reported as a final value.
- **Given** one valid Approved plan matches and actual Operating Profit is complete, **when** analytics is requested, **then** planned-versus-actual and achievement measures follow the backend response.
- **Given** no matching Approved plan exists, multiple matching plans exist, or actual Operating Profit is incomplete, **when** analytics is requested, **then** achievement reports the applicable unavailable/ambiguous/incomplete state rather than a fabricated percentage.

### Compare exhibitions and preserve warnings

As an Event Manager, I want to compare selected exhibitions so that I can review returned values and assess their comparability.

- **Given** multiple exhibitions and periods are submitted to the comparison endpoint, **when** the response is returned, **then** each returned exhibition result and available combined metric is displayed.
- **Given** period dates/types differ, completeness differs, or an exhibition is excluded, **when** comparison completes, **then** backend warnings and exclusion reasons are shown rather than hidden.
- **Given** an exhibition has synthetic financial data, **when** it appears in analytics or comparison, **then** the synthetic-data indicator remains visible.

### Review the Dashboard in shared reporting context

As an Event Manager, I want the Dashboard to reflect the selected Exhibition and active reporting period so that its overview agrees with the Analytics context.

- **Given** a shared analytics configuration exists for the selected Exhibition, **when** Dashboard requests analytics, **then** it uses the applicable shared dates, period type and selected plan context.
- **Given** the active reporting period changes, **when** Dashboard refreshes, **then** it requests fresh backend analytics for that context.
- **Given** catalogue or analytics data is loading, empty, unavailable or errored, **when** the Dashboard renders, **then** an explicit state is shown and invented financial values are not displayed.

## Error, security and status scenarios

### Communicate validation, not-found and conflict conditions

As a user of the prototype, I want predictable errors so that I can understand and correct rejected requests.

- **Given** request data fails validation or cannot be parsed, **when** the API rejects it, **then** it returns HTTP 400 and a message/field errors where handled by the shared exception response.
- **Given** a requested record does not exist, **when** it is retrieved or changed, **then** the API returns HTTP 404.
- **Given** a duplicate conflicts with existing data or a workflow transition is invalid/repeated, **when** the operation is attempted, **then** the API returns HTTP 409 where the corresponding conflict handler applies.
- **Given** an action is a financial transition, **when** a caller uses the current MVP API, **then** no authentication/role check is currently enforced; this is a known limitation, not an acceptance claim for a secure production system.
