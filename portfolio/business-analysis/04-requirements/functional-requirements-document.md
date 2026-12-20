# MesseFlow — Functional Requirements Document

**Status:** Reconstructed portfolio artifact based on available project context, current implementation and existing portfolio documents. Not a recovered or formally approved requirements baseline. MF-FR identifiers are portfolio-local.

## Purpose and actors

This document describes the local MVP. The Event Manager is a target-user assumption. Workbook preparer, financial reviewer, allocation proposer/reviewer and plan approver are assumed task roles; the application does not authenticate or distinguish these roles. “Implemented—observed” describes code/UI behavior, not formal approval.

## Functional requirements

### Exhibition catalogue

**MF-FR-001 — Read supported exhibitions.** Actor: Event Manager/workbook preparer. Preconditions: application and database available. Behavior: list the supported catalogue and retrieve by database ID; current supported entries are ITB Berlin, Demo Exhibition A and Demo Exhibition B. Exceptions: unknown ID returns not found; public writes are absent. Rules: MF-BR-001/002. **Status:** Implemented—observed; GET /api/exhibitions and GET /api/exhibitions/{id}.

**MF-FR-002 — Preserve exhibition identity and code.** Actor: import service. Preconditions: supported catalogue entry exists. Behavior: use generated database ID for internal financial relationships and stable unique code for workbook identity; code is not publicly editable. Exceptions: unresolved code or name mismatch is rejected. Rules: MF-BR-002. **Status:** Implemented—observed.

**MF-FR-003 — Identify synthetic data.** Actor: Event Manager/backend. Behavior: identify demo exhibitions and expose synthetic classification inherited by related financial records; import cannot override it. Rules: MF-BR-003. **Status:** Implemented—observed.

### Revenue

**MF-FR-004 — Read Revenue records/details.** Actor: Event Manager. Preconditions: exhibition/record exists. Behavior: list by exhibition and retrieve a record with available type, dates, amount, counterparty, state and synthetic fields. Exceptions: missing resource returns not found; ordinary create/edit/delete is absent. Rules: MF-BR-002/004. **Status:** Implemented—observed.

**MF-FR-005 — Summarize Revenue by exact date range.** Actor: Event Manager/analytics service. Preconditions: exhibition and both boundaries. Behavior: separate eligible confirmed Revenue, pending amount and completeness; null is distinct from zero. Exceptions: invalid range rejected; crossing service intervals are not prorated and may leave results incomplete. Rules: MF-BR-005/012/017. **Status:** Implemented—observed.

**MF-FR-006 — Evidence-backed Revenue confirmation.** Actor: assumed Revenue reviewer. Preconditions: record is in a supported pending state and evidence supplied. Behavior: standard confirmation; separate closed-period adjustment transition for Refund/Correction under review. Exceptions: nonblank bounded evidence required; invalid/repeated transition conflicts; missing record not found. Import confirmation is separate. Rules: MF-BR-006/007. **Status:** Implemented—observed; unauthenticated.

### Operating Expenses and allocation

**MF-FR-007 — Read OPEX and allocation history.** Actor: Event Manager. Behavior: list, detail, date-range summary, shared allocation revisions and available period-allocation history. Exceptions: missing IDs return not found. Null pending amount means no numeric amount in that response, not proof no pending record exists. Rules: MF-BR-002/008/011. **Status:** Implemented—observed.

**MF-FR-008 — Evidence-backed OPEX confirmation.** Actor: assumed expense reviewer. Preconditions: supported pending state and evidence. Behavior: record confirmation; it does not confirm allocation. Exceptions: nonblank evidence required; invalid/repeated transitions conflict; unresolved required allocation or period eligibility can keep the expense excluded and summary incomplete. Rules: MF-BR-008/012. **Status:** Implemented—observed; unauthenticated.

**MF-FR-009 — Propose shared allocation.** Actor: assumed allocation proposer. Preconditions: source expense exists and no incompatible period-allocation condition blocks it. Behavior: submit supported driver/destinations; backend validates, calculates and retains a new revision. Incomplete/zero driver input can yield PENDING_ALLOCATION and null portions. Exceptions: invalid driver, duplicate destinations and invalid values are rejected. Frontend does not recalculate. Rules: MF-BR-009/010. **Status:** Implemented—observed.

**MF-FR-010 — Confirm or reject allocation proposal.** Actor: assumed reviewer. Preconditions: proposal exists; confirmation requires latest PROPOSED and source CONFIRMED_ELIGIBLE. Behavior: use supported decision operations and retain history. Exceptions: invalid transitions conflict; pending/unapproved allocation is excluded. Public period-allocation decision flow is absent. Rules: MF-BR-009/010. **Status:** Shared flow implemented; period flow not implemented.

**MF-FR-011 — Use latest allocation revision.** Actor: OPEX service. Preconditions: revisions exist. Behavior: highest/latest revision controls current summary; earlier revisions remain historical. Exceptions: latest pending/null revision does not fall back to earlier numeric proposal. Rules: MF-BR-010/011. **Status:** Implemented—observed.

### Financial Plans

**MF-FR-012 — Read plans and resolve matching period.** Actor: Event Manager/analytics service. Behavior: only Approved plans for same exhibition and exact start/end boundaries qualify; multiple matches remain ambiguous until eligible plan ID is explicitly selected. Exceptions: Draft/ineligible selection is not accepted; no match is unavailable. Rules: MF-BR-013/014. **Status:** Implemented—observed.

**MF-FR-013 — Approve Draft plan.** Actor: assumed plan approver. Preconditions: existing plan in Draft. Behavior: Draft-to-Approved transition. Exceptions: invalid/repeated transition conflicts; missing plan not found; approval does not resolve ambiguity. Rules: MF-BR-013/014. **Status:** Implemented—observed; unauthenticated.

**MF-FR-014 — Preserve plan amounts and period meaning.** Actor: import/backend. Behavior: plan period is separate from exhibition dates; planned Operating Profit follows backend behavior and is not recalculated in frontend. Exceptions: boundaries and amount rules are validated; imported plan starts Draft. Rules: MF-BR-013/015. **Status:** Implemented—observed.

### Excel Import

**MF-FR-015 — Upload supported workbook.** Actor: assumed workbook preparer. Preconditions: .xlsx supplied. Behavior: accept the implemented four sheets: Exhibition, Revenue, Operating Expenses, Financial Plan; create batch/preview. Exceptions: unsupported format/layout is rejected or batch fails according to failure stage; no silent overwrite. Rules: MF-BR-015/016. **Status:** Implemented—observed.

**MF-FR-016 — Validate and classify rows.** Actor: import service. Behavior: validate headers, exhibition identity, required data, types, dates, amounts and identifiers; return VALID, INVALID, DUPLICATE, CONFLICT or EXCLUDED with issues where applicable. Native Excel date and numeric amount cells are required by the mapping. Rules: MF-BR-003–005/008/015/016. **Status:** Implemented—observed.

**MF-FR-017 — Correct supported invalid fields.** Actor: workbook preparer. Preconditions: mutable batch and correctable Invalid row. Behavior: accept allowlisted fields and revalidate. Exceptions: exhibition identity, transaction ID, plan ID and original transaction ID are not correctable; closed batch rejected. Rules: MF-BR-016. **Status:** Implemented—observed.

**MF-FR-018 — Exclude eligible row.** Actor: workbook preparer. Preconditions: mutable batch. Behavior: mark row EXCLUDED; it cannot be selected for confirmation. Exclusion does not delete database data. Rules: MF-BR-016. **Status:** Implemented—observed.

**MF-FR-019 — Confirm selected valid rows or cancel.** Actor: workbook preparer. Preconditions: preview-ready batch and valid selected row IDs. Behavior: persist selected valid rows or cancel mutable batch; Revenue/OPEX starts pending financial confirmation and plans Draft. Exceptions: invalid/duplicate/conflict/excluded rows cannot be treated as valid; closed batch actions rejected. Batch confirmation does not financially confirm records. Rules: MF-BR-006/015/016. **Status:** Implemented—observed.

### Analytics and Dashboard

**MF-FR-020 — Request analytics for a reporting period.** Actor: Event Manager/Dashboard/Analytics. Preconditions: exhibition and valid period type/bounds. Behavior: return backend Revenue, OPEX, Operating Profit, plan achievement, planned vs actual, deviations, statuses, pending values, completeness, warnings and synthetic markers where available. Dates are supplied together; end cannot precede start. Supported types: MONTH, QUARTER, FULL_EXHIBITION_PERIOD. Rules: MF-BR-012–014/017. **Status:** Implemented—observed.

**MF-FR-021 — Respect calculation eligibility and completeness.** Actor: analytics service. Behavior: Operating Profit requires complete Revenue and OPEX; Financial Plan Achievement requires complete actual Operating Profit and eligible plan resolution. Frontend displays backend measures and does not calculate financial formulas. Exceptions: pending/incomplete inputs and missing/ambiguous plans remain unavailable/status-bearing; no fallback to zero. Rules: MF-BR-012–014. **Status:** Implemented—observed.

**MF-FR-022 — Compare exhibitions.** Actor: Event Manager. Behavior: return per-exhibition values, determinable aggregates, completeness, synthetic classification, warnings and excluded reasons. Exceptions: period/completeness mismatch affects comparability; partial aggregates remain incomplete and nulls are not silently zero. Rules: MF-BR-017/018. **Status:** Implemented—observed.

**MF-FR-023 — Display analytics faithfully.** Actor: Event Manager. Behavior: show scope, backend-fed actual/planned results, deviations, charts, pending values, completeness, warnings and plan resolution; require explicit choice for ambiguous plan matches. Exceptions: loading, empty, error, unavailable and incomplete states remain distinct; no mock metrics. Rules: MF-BR-014/017/018. **Status:** Implemented—observed.

**MF-FR-024 — Dashboard follows selected reporting context.** Actor: Event Manager. Behavior: load catalogue and request real analytics for selected exhibition/active period; display synthetic/completeness information. Exceptions: no hardcoded KPI fallback; unavailable/incomplete states shown. Rules: MF-BR-001/017. **Status:** Implemented—observed.

### Saved Analytics configurations

**MF-FR-025 — Save and manage Analytics configurations.** Actor: Event Manager (target-user assumption). Preconditions: an Exhibition and valid reporting period are selected to save a new configuration. Behavior: save a named configuration containing a generated unique ID, name, Exhibition ID, period start/end, period type, selected Financial Plan ID (nullable), and comparison Exhibition IDs in this browser's `localStorage`; allow opening, renaming and deleting saved configurations. Opening restores available configuration selections and requests fresh backend analytics when a tracked single-analytics input changes; comparison data is refreshed when at least two comparison Exhibitions remain available. **Known limitation:** if opening changes only comparison selections, or restores an otherwise identical single-analytics configuration, the page clears the displayed single-analytics result but its fetch effect may not run again. Financial result snapshots are not stored. Invalid or duplicate stored entries are ignored with a warning. A missing Exhibition prevents opening; unavailable comparison Exhibitions are removed with a notice; a no-longer-eligible selected plan is cleared with a notice. Storage write failure is surfaced to the user. The last-used Analytics configuration is separately held in `sessionStorage` for the current browser session. **Status:** Save/rename/delete and configuration restoration are implemented; unconditional fresh single-analytics fetch on every open is not fully supported. This portfolio requirement is reconstructed and not formally approved. Persistence is browser-profile-local and is not server-side or cross-device.

## Errors, boundaries and traceability

Global handling uses status/error/message and field errors where available. Broad outcomes include 400 validation, 404 missing resource and 409 conflict; import also exposes batch/row states. Per-route schemas are in the API reference and are not assumed identical for every failure.

No public catalogue/financial CRUD or delete, authentication/authorization, public period-allocation decisions, template-generation endpoint, additional workbook mapping or external integration is implied. Original BR-01–33, US-01–39 and FIN wording is unavailable; no historical mapping is asserted. See the requirements catalogue, rule catalogue, prioritization, existing Functional Design and BPMN catalog.
