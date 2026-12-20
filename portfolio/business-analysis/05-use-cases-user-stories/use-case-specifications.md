# MesseFlow — Use Case Specifications

**Status:** Reconstructed specifications based on observable MVP behavior. UC and related AC identifiers are portfolio-local. Actors named as reviewers/preparers/approvers are assumptions, not configured application roles.

## UC-01 — Select Exhibition and review catalogue

- **Goal:** Identify the supported Exhibition and establish its stable catalogue identity.
- **Primary actor:** Event Manager (target-user assumption); **supporting actor:** Exhibition API.
- **Trigger:** User opens the catalogue or selects an Exhibition context.
- **Preconditions:** Application and catalogue are available.
- **Main flow:** 1. Request the supported catalogue. 2. Review returned entries and their database IDs/codes. 3. Request an entry by ID when needed. 4. Use the selected catalogue identity as the context for later reads.
- **Alternative flows:** None required by the observed catalogue API.
- **Exceptions:** Unknown or unsupported ID returns not found; the API does not substitute another Exhibition. Public catalogue writes are not exposed.
- **Postconditions:** The user has the identity of the selected supported Exhibition; no record is changed.
- **Related requirements/rules:** MF-FR-001–003; MF-BR-001–003.
- **Acceptance criteria:** AC-34 (catalogue reads); AC-02 separately covers workbook identity resolution.
## UC-02 — Import and review workbook

- **Goal:** Validate workbook rows before creating selected financial records.
- **Primary actor:** Workbook preparer (assumed); **supporting actor:** MesseFlow import service.
- **Trigger:** Preparer uploads a workbook.
- **Preconditions:** Application available; workbook is .xlsx in the supported four-sheet mapping; catalogue identity can be resolved.
- **Main flow:** 1. Upload workbook. 2. System parses supported sheets and validates rows. 3. System creates batch preview and row statuses/errors. 4. Preparer reviews VALID, INVALID, DUPLICATE, CONFLICT and EXCLUDED distinctions. 5. Preparer may correct supported fields on eligible invalid rows or exclude eligible rows. 6. Preparer selects valid rows and confirms batch, or cancels a mutable batch. 7. System returns batch and persisted IDs where available.
- **Alternative flows:** A. Correct a supported invalid field; system revalidates. B. Exclude row; it is not selected for confirmation. C. Cancel preview-ready batch.
- **Exceptions:** Unsupported layout/file, invalid headers/cells, unresolved or mismatched exhibition, invalid row data, closed batch, or invalid row IDs produce validation/failure/conflict response; existing records are not overwritten.
- **Postconditions:** Confirmed batch creates selected valid rows only. Revenue/OPEX remain pending financial confirmation; plans are Draft. Batch confirmation does not perform those later transitions.
- **Related requirements/rules:** MF-FR-015–019; MF-BR-003, 006, 015, 016.
- **Acceptance criteria:** AC-01–AC-06.

## UC-03 — Review and confirm Revenue

- **Goal:** Review exhibition-scoped Revenue and perform an evidence-backed supported confirmation.
- **Primary actor:** Event Manager; **assumed role:** Revenue reviewer; **supporting actor:** Revenue service.
- **Trigger:** User opens Revenue or requests confirmation.
- **Preconditions:** Exhibition/record exists; reporting dates supplied together for summary; record status is eligible for the selected confirmation route.
- **Main flow:** 1. Read records/detail and optional date-range summary. 2. Inspect type, dates, amount, counterparty and status. 3. Provide nonblank evidence reference/description. 4. Call standard confirmation for PENDING_CONFIRMATION or separate closed-period adjustment operation for eligible Refund/Correction under review. 5. Service validates and returns updated state.
- **Alternative flows:** Pending values remain separate from confirmed values. A closed-period adjustment uses its dedicated transition rather than standard confirmation.
- **Exceptions:** Missing record, blank/oversized evidence, unsupported status/type or repeated transition returns validation/not-found/conflict; no invalid transition occurs.
- **Postconditions:** On success, evidence and confirmation state are stored. Summary inclusion remains subject to domain period/eligibility rules.
- **Related requirements/rules:** MF-FR-004–006; MF-BR-004–007, 012.
- **Acceptance criteria:** AC-07–AC-10, AC-35 (Revenue list/detail reads).

## UC-04 — Review and confirm Operating Expense

- **Goal:** Review an exhibition expense and perform supported evidence-backed confirmation without conflating expense and allocation state.
- **Primary actor:** Event Manager; **assumed role:** expense reviewer; **supporting actor:** OPEX service.
- **Trigger:** User opens expense list/detail or submits confirmation.
- **Preconditions:** Expense exists; evidence supplied; status is supported for confirmation.
- **Main flow:** 1. Read expense/detail and optional period summary. 2. Inspect amount, dates, supplier/category/status and allocation state where returned. 3. Submit evidence. 4. Service checks state and applies confirmation. 5. Summary separately evaluates period and required allocation eligibility.
- **Alternative flows:** Expense can be confirmed while its allocation still requires a separate proposal/decision; final summary may remain incomplete/exclude it.
- **Exceptions:** Missing record, invalid/repeated state or blank evidence is rejected. Unresolved required allocation does not become eligible through expense confirmation.
- **Postconditions:** Evidence and supported expense status persist; allocation state/history is unchanged by the expense confirmation.
- **Related requirements/rules:** MF-FR-007–008; MF-BR-007–008, 012.
- **Acceptance criteria:** AC-11–AC-14.

## UC-05 — Propose and decide shared expense allocation

- **Goal:** Create a retained shared allocation revision and request a supported decision.
- **Primary actor:** Assumed allocation proposer/reviewer; **supporting actor:** allocation service.
- **Trigger:** User submits proposal or confirm/reject operation.
- **Preconditions:** Source expense exists; shared allocation is applicable; request uses supported driver and destination exhibition inputs.
- **Main flow:** 1. Submit driver and portions. 2. Service validates supported driver, destinations and values. 3. Service calculates and stores a new revision. 4. Service uses latest revision for current state. 5. If it is PROPOSED and source expense is CONFIRMED_ELIGIBLE, reviewer may confirm; supported proposal may alternatively be rejected.
- **Alternative flows:** Missing driver values or zero total can create PENDING_ALLOCATION with null amounts; no confirmation action follows until a valid proposal exists. Earlier revisions remain historical.
- **Exceptions:** Invalid driver/portion/destination, incompatible period allocation, invalid revision status or unconfirmed source prevents the requested transition. Invalid proposal does not become confirmed.
- **Postconditions:** Revision is retained. Only an eligible confirmed allocation can contribute under domain rules. A latest pending/null revision supersedes older revisions in the current summary; no fallback is implied.
- **Related requirements/rules:** MF-FR-009–011; MF-BR-008–011.
- **Acceptance criteria:** AC-15–AC-19.

## UC-06 — Review and approve Financial Plan

- **Goal:** Review a plan and request its valid Draft-to-Approved transition.
- **Primary actor:** Event Manager; **assumed role:** plan approver; **supporting actor:** Financial Plan service.
- **Trigger:** User requests approval from plan view.
- **Preconditions:** Plan exists and is Draft.
- **Main flow:** 1. Read plans and status. 2. Review period/values. 3. Request approval. 4. Service checks current state and transitions to Approved.
- **Alternative flows:** Approved plan may be eligible for analytics only when exact exhibition and period match; plan resolution remains a separate operation.
- **Exceptions:** Missing plan returns not found; non-Draft/repeated transition conflicts. A plan outside matching candidates cannot be used; multiple matching Approved plans remain ambiguous without explicit selection.
- **Postconditions:** Plan status is Approved after success; no analytics plan is silently selected by approval.
- **Related requirements/rules:** MF-FR-012–014; MF-BR-013–014.
- **Acceptance criteria:** AC-20–AC-23.

## UC-07 — Review exhibition analytics

- **Goal:** Inspect backend-calculated exhibition performance for a reporting period and understand completeness/plan resolution.
- **Primary actor:** Event Manager; **supporting actor:** analytics service.
- **Trigger:** User opens Analytics/Dashboard, changes period or requests refresh.
- **Preconditions:** Exhibition selected; supported period type and valid paired date boundaries; optional selected plan belongs to matching Approved candidates.
- **Main flow:** 1. Submit exhibition and period. 2. Backend requests domain summaries and resolves eligible plan(s). 3. Backend returns KPI values, pending amounts, status/completeness, plan resolution, warnings and synthetic indicator. 4. Frontend renders returned values/charts without computing financial formulas. 5. For multiple matching plans, user explicitly selects an eligible plan and requests fresh analytics.
- **Alternative flows:** No approved plan means achievement unavailable; pending or incomplete input makes dependent metrics incomplete/unavailable; complete metrics are displayed when the service says complete.
- **Exceptions:** Invalid boundaries/type or invalid selected plan is rejected. Null is not rendered as zero.
- **Postconditions:** Displayed results correspond to selected scope and latest successful API response; demo records remain marked synthetic.
- **Related requirements/rules:** MF-FR-020–021, 023–024; MF-BR-012, 014, 017.
- **Acceptance criteria:** AC-24–AC-29.

## Scenario distinction

## UC-10 — Manage saved Analytics configurations

- **Goal:** Reuse a named Analytics configuration without persisting financial result snapshots.
- **Primary actor:** Event Manager (target-user assumption); **supporting component:** browser `localStorage` and Analytics frontend.
- **Trigger:** User chooses Save report, Open, Rename or Delete in the Analytics page.
- **Preconditions:** For saving, an Exhibition and valid period are selected. For opening, the saved report's Exhibition is still in the catalogue.
- **Main flow:** 1. User saves a custom name. 2. Frontend stores a unique ID, name, Exhibition ID, date boundaries, period type, optional selected plan ID and comparison Exhibition IDs in browser `localStorage`. 3. User opens a saved item. 4. Frontend restores available configuration values; a changed tracked single-analytics input triggers a fresh backend request, and comparison is refreshed when at least two saved comparison Exhibitions remain available. 5. User may rename or delete; deletion requires browser confirmation.
- **Alternative flows:** Invalid/duplicate saved entries are ignored with a warning. Unavailable comparison Exhibitions are omitted with a notice. If the selected plan is no longer eligible, it is cleared and analytics reloads without it. The last-used Analytics configuration is separately restored from `sessionStorage` during the current browser session.
- **Exceptions/known limitation:** A missing saved Exhibition prevents opening and displays an explanation. If browser storage cannot be read, the page uses an empty/fallback configuration with a warning; if a write fails, the operation reports an error and does not update the in-memory saved list as successful. If a report is opened with an unchanged single-analytics configuration, or changes only its comparison selection, the current code clears the single-analytics result without reliably triggering a new single-analytics request. This is a confirmed frontend limitation, not desired behavior.
- **Postconditions:** Successful save/rename/delete updates browser-local saved configuration. Opening a changed tracked configuration requests fresh analytics; unconditional refresh for identical single-analytics parameters is not guaranteed. Saved financial results are never used because none are stored.
- **Related requirements:** MF-FR-025. No additional business rule or BPMN process is asserted. Actors are assumptions; no account synchronization is implemented.
- **Acceptance criteria:** AC-30–AC-33.

## Scenario distinction

All demo financial data is synthetic. Historical Scenario A (before pending expense records) had Revenue €73,250, OPEX €40,050, Operating Profit €33,200 and achievement 94.86%. Current Scenario B has OPEX €40,050 confirmed, €1,200 pending confirmation and €800 pending allocation, so OPEX is incomplete and current Operating Profit/achievement may be unavailable/incomplete. Scenario A values are not current complete analytics results.
