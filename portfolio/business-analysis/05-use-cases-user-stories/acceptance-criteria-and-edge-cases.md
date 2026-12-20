# MesseFlow — Acceptance Criteria and Edge Cases

**Status:** Reconstructed, testable criteria for current prototype behavior. These are portfolio-local AC identifiers, not recovered approved acceptance criteria. Actor roles are assumptions; no criterion implies authentication.

## Excel Import — UC-02

**AC-01 Supported upload**
- Given a supported nonempty .xlsx workbook with the four required sheets and valid headers, when the preparer uploads it, then the system creates a preview batch and exposes row results.
- Given unsupported file/layout or required sheet/header failure, when uploaded, then it is rejected or the batch reports failure details and no invalid records are persisted.

**AC-02 Exhibition identity**
- Given a workbook exhibition code and name match the catalogue, when rows are validated, then they resolve to that catalogue entry and internal records use its database identity.
- Given code/name is unresolved or mismatched, when validation runs, then the row/batch is reported invalid and is not associated with another exhibition.

**AC-03 Row validation and states**
- Given a row has valid required values, cell types, dates, identifiers and amount rules, when preview validation runs, then it can be VALID.
- Given a row is malformed, when validation runs, then it is INVALID with details where supplied.
- Given identifiers/data repeat or conflict, when classification runs, then DUPLICATE and CONFLICT remain distinguishable; existing data is not overwritten.
- Given a row is excluded, when batch confirmation occurs, then it is not persisted as a selected row.

**AC-04 Correction**
- Given an eligible Invalid row in a mutable batch, when an allowed correction is submitted, then the row is revalidated and its current status/errors are refreshed.
- Given correction attempts immutable or unsupported fields, when submitted, then the request is rejected or row remains invalid; transaction/exhibition/plan identity is not silently changed.

**AC-05 Batch confirmation**
- Given selected rows are VALID in a preview-ready batch, when batch confirmation succeeds, then only those valid selected rows are created.
- Given imported Revenue/OPEX rows are created, then their financial status remains pending confirmation; imported plan remains Draft.
- Given batch confirmation succeeds, then that event alone does not confirm financial records.

**AC-06 Cancellation and closed batch**
- Given a batch is mutable and preview-ready, when cancelled, then it becomes cancelled and cannot be confirmed.
- Given a batch is closed, when correction/exclusion/cancel is attempted, then the operation is rejected without reopening it.

## Revenue confirmation — UC-03

**AC-07 Standard confirmation**
- Given a Revenue record is PENDING_CONFIRMATION and evidence is nonblank, when standard confirmation is submitted, then supported transition succeeds and evidence/status are returned.
- Given evidence is blank or over limit, when submitted, then validation fails and status is unchanged.

**AC-08 Closed-period adjustment**
- Given a Refund/Correction is in PENDING_CLOSED_PERIOD_REVIEW, when dedicated adjustment confirmation with evidence is submitted, then the supported transition can succeed.
- Given standard Revenue or an ineligible type/state uses the closed-period route, when submitted, then operation conflicts and state remains unchanged.

**AC-08 scope note:** This criterion specifies the implemented review-state/evidence transition only. It does not settle the accounting policy for attribution, reopening, or restatement of a closed reporting period; Product Owner clarification remains required.

**AC-09 Invalid/repeated confirmation**
- Given record does not exist, when confirmation is requested, then API returns not found.
- Given record is already confirmed or otherwise ineligible, when repeated/invalid confirmation is requested, then API returns conflict and does not apply a second transition.

**AC-10 Pending Revenue and period summary**
- Given pending Revenue overlaps a requested period, when summary is returned, then pending remains separate from confirmed eligible Revenue.
- Given a service interval crosses the period boundary, when a final total is evaluated, then it is not silently prorated or represented as a complete eligible contribution.

## OPEX confirmation — UC-04

**AC-11 Confirm supported pending expense**
- Given an expense is in a supported pending state and evidence is nonblank, when confirmation is requested, then supported state transition succeeds.
- Given evidence is blank or record missing, when requested, then validation/not-found is returned without an invalid state change.

**AC-12 Repeat/ineligible confirmation**
- Given an expense is already confirmed or in an unsupported state, when confirmation is repeated, then conflict is returned and the state is unchanged.

**AC-13 Separate allocation state**
- Given expense confirmation succeeds while a required allocation remains unresolved, when OPEX summary is calculated, then expense confirmation does not confirm allocation and unresolved amount is not treated as final eligible OPEX.

**AC-14 Incomplete/pending summary**
- Given pending confirmation/allocation amounts exist, when summary is returned, then available pending values are distinct from confirmed OPEX and incompleteness is exposed.
- Given a pending amount is null, then UI may state no numeric amount is available; it must not claim this proves there is no pending allocation record or display null as €0.

## Shared allocation — UC-05

**AC-15 Valid proposal**
- Given a supported driver and valid unique destinations/driver values are provided, when proposal is submitted, then service retains a new revision and returns its resulting state/portions.

**AC-16 Invalid proposal**
- Given driver is unsupported, destinations duplicate/invalid, values violate domain validation, or proposal conflicts with period allocation, when submitted, then request is rejected and no invalid proposal is treated as confirmed.

**AC-17 Incomplete driver inputs**
- Given required driver values are missing or total driver value is zero, when proposal is submitted and service accepts that shape, then revision is PENDING_ALLOCATION and allocated portions may be null; it is excluded from confirmed totals.

**AC-18 Allocation decision**
- Given latest revision is PROPOSED and source expense is CONFIRMED_ELIGIBLE, when reviewer confirms it, then the supported decision is stored.
- Given proposal is eligible for rejection, when reviewer rejects it, then status is rejected and revision remains in history.
- Given latest revision is pending or source expense is not eligible, when confirmation is requested, then conflict is returned and allocation remains unconfirmed.

**AC-19 Latest-revision precedence**
- Given an older revision has a numeric proposal and a newer revision is PENDING_ALLOCATION with null amounts, when summary is evaluated, then newest revision is authoritative and older amount is historical only; summary does not fall back.

## Financial Plan — UC-06

**AC-20 Draft approval**
- Given plan is Draft, when approval is requested, then state may transition to Approved.
- Given plan does not exist, when approval is requested, then not found is returned.

**AC-21 Invalid/repeated approval**
- Given plan is already Approved or otherwise not Draft, when approval is repeated, then conflict is returned and state remains unchanged.

**AC-22 Plan matching**
- Given one Approved plan matches the same exhibition and exact period boundaries, when resolver runs, then it may be eligible.
- Given no Approved plan matches, when resolver runs, then achievement is unavailable for lack of eligible plan; Draft is not used.

**AC-23 Multiple matching plans**
- Given multiple Approved plans match, when analytics is requested without explicit selection, then resolution stays ambiguous and no plan is silently selected.
- Given user selects one matching eligible plan, when fresh analytics is requested, then backend uses the explicit selection.

## Analytics — UC-07

**AC-24 Valid period request**
- Given supported period type and valid start/end dates are supplied together with end not before start, when analytics is requested, then response is scoped to the requested exhibition and boundaries.
- Given only one boundary or end before start, when request is made, then validation error is returned.

**AC-25 Complete metrics**
- Given Revenue and OPEX are both complete, when analytics is calculated, then Operating Profit equals backend Revenue less backend OPEX.
- Given actual Operating Profit is complete and a uniquely eligible or explicitly selected matching Approved plan exists, then plan achievement/planned-versus-actual follow backend result.

**AC-26 Incomplete financial data**
- Given Revenue or OPEX is incomplete, when analytics is requested, then Operating Profit is incomplete/unavailable and is not calculated as though missing input were zero.
- Given actual Operating Profit is incomplete, then Financial Plan Achievement is not calculated.
- Given pending values exist, then they remain separately visible and do not enter confirmed totals.

**AC-27 Missing plan**
- Given no matching Approved plan exists, when analytics is requested, then actual KPIs can still be returned according to completeness, while plan comparison/achievement is unavailable with resolver status/warning.

**AC-28 Ambiguity**
- Given multiple matching Approved plans exist and no plan ID is selected, then no plan is automatically chosen.
- Given selected plan ID is not a matching Approved candidate, then request is rejected or remains ineligible according to API contract.

**AC-29 Synthetic and comparison results**
- Given records inherit synthetic classification, when analytics/comparison returns, then synthetic indicator is retained.
- Given comparison entries differ by supported period/completeness/plan conditions, then warnings and excluded reasons are shown; a partial subtotal remains marked incomplete.

## Saved Analytics configurations — UC-10

**AC-30 Save configuration locally**
- Given an Exhibition and valid reporting boundaries are selected, when the user saves a named report, then the browser stores a unique report ID, name, Exhibition ID, period start/end, period type, nullable selected plan ID and comparison Exhibition IDs in `localStorage`.
- Given multiple reports are saved, then each saved report remains a separate configuration; financial result/API response snapshots are not stored.

**AC-31 Open and refresh configuration**
- Given a saved report references an Exhibition in the current catalogue and opening it changes a tracked single-analytics input, when the user opens it, then the page restores its available dates, period type, plan selection and comparison selection and requests fresh analytics from the backend.
- Given opening a report changes only its comparison Exhibition selection, or restores the same single-analytics inputs already active, then source inspection shows that the page clears the single-analytics result without reliably triggering a fresh single-analytics request; this is a known implementation gap against unconditional refresh behavior.
- Given the saved Exhibition is no longer available, when the report is opened, then it cannot be opened and the page explains why.
- Given one or more comparison Exhibitions are no longer available, when the report is opened, then unavailable selections are removed and the user is notified.
- Given the selected plan is no longer eligible for the restored period, when the backend response rejects or does not resolve it, then the frontend clears that selection, explains the change and reloads without it.

**AC-32 Rename and delete**
- Given a saved report exists, when the user renames it with a nonblank name, then the saved configuration keeps its ID and all configuration values while the name changes.
- Given a saved report exists, when the user confirms deletion, then it is removed from browser-local saved reports; when deletion is cancelled, it remains.

**AC-33 Invalid or unavailable browser storage**
- Given saved-report storage contains invalid data, duplicate IDs or malformed JSON, when the page reads it, then invalid entries are ignored (or the invalid collection is treated as empty) and a warning is shown; valid saved entries remain available where parsing permits.
- Given the browser refuses a saved-report write, when the user saves/renames/deletes, then the page reports the failure and does not present the failed write as successful.
- Given the last Analytics configuration is invalid or unavailable in `sessionStorage`, when Analytics initializes, then the invalid prior configuration is ignored and the page uses its available fallback context with a warning where returned by the storage helper.

## Scenario evidence note

These criteria must be exercised against current pending Scenario B when demonstrating current state: OPEX confirmed €40,050, pending confirmation €1,200, pending allocation €800; current OPEX incomplete and dependent Operating Profit/achievement unavailable/incomplete. Historical Scenario A figures (Revenue €73,250, OPEX €40,050, Operating Profit €33,200, achievement 94.86%) are pre-pending only. All demo financial data is synthetic.
## Catalogue and Revenue read operations

**AC-34 Read the supported Exhibition catalogue — UC-01**
- Given the catalogue is available, when the user requests `GET /api/exhibitions`, then the response contains only supported catalogue entries and preserves each entry's database ID and stable code.
- Given an ID belongs to a supported Exhibition, when `GET /api/exhibitions/{id}` is requested, then the response represents that exact Exhibition; given an unknown or unsupported ID, then the API returns not found and does not substitute another entry.

**AC-35 Read Revenue records and details — UC-03**
- Given an Exhibition exists, when `GET /api/exhibitions/{exhibitionId}/revenue` is requested, then every returned Revenue record belongs to that Exhibition and the response exposes its available transaction details and status.
- Given a Revenue record exists, when `GET /api/revenue/{revenueId}` is requested, then the response represents that exact record; given it does not exist, then the API returns not found.
