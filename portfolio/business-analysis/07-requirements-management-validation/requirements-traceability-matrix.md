# MesseFlow — Requirements Traceability Matrix

**Document status:** Reconstructed portfolio artifact. It is not a recovered, approved requirements baseline. `MF-FR` and `MF-NFR` are portfolio-local identifiers. `SRC-01`–`SRC-20` are row handles for the existing reconstructed story headings; `SRC-21` is a newly added portfolio-local Saved Reports story, not an original US identifier. No original BR, US or FIN identifier is assigned here.

## Traceability conventions

- Functional and non-functional requirements are from [`04-requirements/requirements-catalogue.md`](../04-requirements/requirements-catalogue.md).
- Business rules `MF-BR-001`–`MF-BR-022`, use cases `UC-01`–`UC-10`, and acceptance criteria `AC-01`–`AC-35` are portfolio-local and reconstructed. See the [business rules catalogue](../04-requirements/business-rules-catalogue.md), [use-case catalogue](../05-use-cases-user-stories/use-case-catalogue.md), and [acceptance criteria](../05-use-cases-user-stories/acceptance-criteria-and-edge-cases.md).
- BPMN references are filenames under [`../03-bpmn/`](../03-bpmn/bpmn-process-catalog.md). `—` means no direct process mapping is appropriate or available.
- Entity names refer to the current data dictionary and ERD: Exhibition, Revenue, OperatingExpense, FinancialPlan, ImportBatch, ImportRow, ExpenseAllocation, ExpenseAllocationPortion, ExpensePeriodDistribution, ExpensePeriodPortion.
- `TS-01`–`TS-43` are proposed business-level scenarios in [test-scenarios.md](test-scenarios.md). They are test designs, not evidence that those scenarios were executed or passed.
- Story references point to headings in [`user-stories-and-acceptance-criteria.md`](../../02-requirements/user-stories-and-acceptance-criteria.md) through the local SRC mapping. An empty story mapping is an explicit gap, not an omitted original story ID.

## Functional requirements

| Requirement | Rule(s) | BPMN | Use case | Story ref | AC | Data entities | Scenario(s) | Traceability assessment |
|---|---|---|---|---|---|---|---|---|
| MF-FR-001 | MF-BR-001, 002 | — | UC-01 | SRC-01 | AC-34 | Exhibition | TS-42 | Direct supported-catalogue list/detail coverage; unknown IDs are not substituted. |
| MF-FR-002 | MF-BR-002 | financial-data-import.bpmn | UC-01, UC-02 | SRC-02 | AC-02 | Exhibition; Revenue; OperatingExpense; FinancialPlan | TS-02 | Good; technical identity/code path represented. |
| MF-FR-003 | MF-BR-003 | financial-data-import.bpmn; financial-analytics.bpmn | UC-01, UC-02, UC-07, UC-08 | SRC-02 | AC-29 | Exhibition; Revenue; OperatingExpense; FinancialPlan | TS-03 | Good for synthetic inheritance; policy evidence is reconstructed. |
| MF-FR-004 | MF-BR-002, 004 | revenue-confirmation.bpmn | UC-03 | SRC-03 | AC-35 | Revenue; Exhibition | TS-43 | Direct Revenue exhibition-list and record-detail read coverage. |
| MF-FR-005 | MF-BR-005, 012, 017 | financial-analytics.bpmn | UC-03, UC-07 | SRC-03 | AC-10, AC-24, AC-26 | Revenue; Exhibition | TS-05, TS-06 | Partial: period-overlap behavior and summary null semantics need endpoint-specific examples. |
| MF-FR-006 | MF-BR-007 | revenue-confirmation.bpmn | UC-03 | SRC-04, SRC-06, SRC-20 | AC-07, AC-08, AC-09 | Revenue | TS-07, TS-08, TS-40 | Closed-period route is mapped to TS-40 for implemented transition mechanics only; accounting treatment remains unresolved. Actor attribution is absent because auth is not implemented.
| MF-FR-007 | MF-BR-008, 011, 012 | operating-expense-confirmation.bpmn; shared-expense-allocation.bpmn | UC-04, UC-05 | SRC-07, SRC-10 | AC-13, AC-14 | OperatingExpense; ExpenseAllocation; ExpenseAllocationPortion; ExpensePeriodDistribution; ExpensePeriodPortion | TS-09, 10 | Partial: period-allocation decisions are not exposed through a public API. |
| MF-FR-008 | MF-BR-007, 008, 012 | operating-expense-confirmation.bpmn | UC-04 | SRC-08, SRC-20 | AC-11, AC-12, AC-13 | OperatingExpense; ExpenseAllocation; ExpensePeriodDistribution | TS-11, TS-12 | Good for evidence and pending distinction; assumed reviewer role is unenforced. |
| MF-FR-009 | MF-BR-009, 010 | shared-expense-allocation.bpmn | UC-05 | SRC-09 | AC-15, AC-16, AC-17 | OperatingExpense; ExpenseAllocation; ExpenseAllocationPortion | TS-13, TS-14, TS-16 | Good for proposal and validation; implementation controls formula. |
| MF-FR-010 | MF-BR-009, 010 | shared-expense-allocation.bpmn | UC-05 | SRC-09, SRC-10, SRC-20 | AC-18 | OperatingExpense; ExpenseAllocation; ExpenseAllocationPortion | TS-15, TS-16 | Partial: shared decision API exists; period-allocation proposal/decision API is missing. |
| MF-FR-011 | MF-BR-010, 011 | shared-expense-allocation.bpmn; financial-analytics.bpmn | UC-05, UC-07 | SRC-09 | AC-19 | ExpenseAllocation; ExpenseAllocationPortion | TS-17 | Good for latest-revision precedence; persistent audit requirements beyond revisions are not established. |
| MF-FR-012 | MF-BR-013, 014 | financial-plan-approval.bpmn; financial-analytics.bpmn | UC-06, UC-07 | SRC-11 | AC-22, AC-23, AC-27, AC-28 | FinancialPlan; Exhibition | TS-18, TS-19 | Good for exact matching and ambiguity; explicit plan selection is a request configuration, not plan mutation. |
| MF-FR-013 | MF-BR-013, 014 | financial-plan-approval.bpmn | UC-06 | SRC-11, SRC-20 | AC-20, AC-21 | FinancialPlan | TS-20 | Good for Draft-to-Approved transition; unauthenticated. |
| MF-FR-014 | MF-BR-013, 015 | financial-plan-approval.bpmn; financial-data-import.bpmn | UC-02, UC-06 | SRC-12 | AC-03, AC-22 | FinancialPlan; ImportRow | TS-21 | Partial: source policy wording is unavailable; import and service behavior are implementation evidence. |
| MF-FR-015 | MF-BR-015, 016 | financial-data-import.bpmn | UC-02 | SRC-13 | AC-01 | ImportBatch; ImportRow | TS-22 | Good for supported workbook flow; no template-download API. |
| MF-FR-016 | MF-BR-003–005, 008, 015, 016 | financial-data-import.bpmn | UC-02 | SRC-05, SRC-12–14, SRC-20 | AC-02, AC-03 | ImportBatch; ImportRow; Exhibition; Revenue; OperatingExpense; FinancialPlan | TS-23, TS-24 | Good for row classes; exact importer mapping remains version-sensitive. |
| MF-FR-017 | MF-BR-016 | financial-data-import.bpmn | UC-02 | SRC-15 | AC-04 | ImportBatch; ImportRow | TS-25 | Good for allowlisted correction; mutable fields are API-contract-specific. |
| MF-FR-018 | MF-BR-016 | financial-data-import.bpmn | UC-02 | SRC-15 | AC-03 | ImportBatch; ImportRow | TS-26 | Good for exclusion; exclusion does not mean deletion. |
| MF-FR-019 | MF-BR-006, 015, 016, 022 | financial-data-import.bpmn | UC-02 | SRC-16 | AC-05, AC-06 | ImportBatch; ImportRow; Revenue; OperatingExpense; FinancialPlan | TS-27, TS-41 | Cancellation status and closed-batch rejection are covered by observed rule MF-BR-022. |
| MF-FR-020 | MF-BR-012–014, 017 | financial-analytics.bpmn | UC-07, UC-08, UC-09 | SRC-03, 07, 17–19 | AC-24 | Revenue; OperatingExpense; FinancialPlan; Exhibition | TS-28 | Good for supported period request; period/date semantics must follow API response. |
| MF-FR-021 | MF-BR-012–014 | financial-analytics.bpmn | UC-07 | SRC-17 | AC-25, AC-26, AC-27, AC-28 | Revenue; OperatingExpense; FinancialPlan; ExpenseAllocation; ExpensePeriodDistribution | TS-29 | Good for completeness and plan eligibility; no frontend formula ownership. |
| MF-FR-022 | MF-BR-017–019 | financial-analytics.bpmn | UC-08 | SRC-18 | AC-29 | Exhibition; Revenue; OperatingExpense; FinancialPlan | TS-30 | Partial: comparison warnings/exclusions are returned by backend; no independent comparability policy is asserted. |
| MF-FR-023 | MF-BR-014, 017, 018 | financial-analytics.bpmn | UC-07, UC-08 | SRC-17, 18 | AC-23, AC-25, AC-26, AC-27, AC-28, AC-29 | API response DTOs; underlying financial entities | TS-28, TS-29, TS-30 | Partial: display behavior is implemented; usability/accessibility validation is not evidenced. |
| MF-FR-024 | MF-BR-001, 017 | financial-analytics.bpmn | UC-09 | SRC-19 | AC-24, AC-26 | Exhibition; Revenue; OperatingExpense; FinancialPlan | TS-28, 29 | Good for shared exhibition/reporting context; session-state behavior is frontend-specific. |
| MF-FR-025 | — | — | UC-10 | SRC-21 | AC-30–AC-33 | Browser `localStorage` / `sessionStorage`; no database entity | TS-36–TS-39 | Configuration save/management/restoration implemented; fresh single-analytics fetch on every open is incomplete when tracked inputs do not change. Reconstructed requirement, not PO-approved; browser-profile-local only. |

## Explicit mappings for audit-listed acceptance criteria

The following criterion-level entries make the previously abbreviated or ambiguous mappings explicit. A dash records no directly supported link. These are traceability links to reconstructed portfolio artifacts, not approval or test-execution evidence.

| Acceptance criterion | Functional requirement | Business rule | Use case | Story ref | Proposed test scenario | Evidence / gap |
|---|---|---|---|---|---|---|
| AC-06 Cancellation and closed batch | MF-FR-019 | MF-BR-022 | UC-02 | SRC-16 | TS-27, TS-41 | Existing criterion is supported by preview-ready-only cancellation and closed-batch guards in the importer. |
| AC-08 Closed-period adjustment | MF-FR-006 | MF-BR-007 (evidence requirement only) | UC-03 | SRC-06 | TS-40 | TS-40 tests the implemented endpoint/state/evidence transition only; accounting treatment of the closed period remains an unresolved PO decision. |
| AC-09 Invalid/repeated confirmation | MF-FR-006 | MF-BR-007 | UC-03 | SRC-04, SRC-20 | TS-08 | The criterion and scenario both cover missing/ineligible/repeated Revenue confirmation outcomes. |
| AC-12 Repeat/ineligible confirmation | MF-FR-008 | MF-BR-007, MF-BR-008 | UC-04 | SRC-08, SRC-20 | TS-12 | The criterion and scenario cover repeated/ineligible OPEX confirmation and unchanged state. |
| AC-14 Incomplete/pending summary | MF-FR-007 | MF-BR-012 | UC-04 | SRC-07 | TS-10 | The criterion and scenario preserve pending/confirmed distinction and null versus numeric zero. |
| AC-17 Incomplete driver inputs | MF-FR-009 | MF-BR-009 | UC-05 | SRC-09 | TS-16 | The scenario specifically covers missing/zero driver inputs, PENDING_ALLOCATION and null portions. |
| AC-18 Allocation decision | MF-FR-010 | MF-BR-010 | UC-05 | SRC-09, SRC-20 | TS-15, TS-16 | Scenarios cover eligible confirm/reject decisions and conflict for pending/ineligible state. |
| AC-21 Invalid/repeated approval | MF-FR-013 | MF-BR-013 | UC-06 | SRC-11, SRC-20 | TS-20 | The scenario covers missing plan and conflict for non-Draft/repeated approval. |
| AC-26 Incomplete financial data | MF-FR-021 | MF-BR-012, MF-BR-014 | UC-07 | SRC-17 | TS-29 | The scenario covers incomplete Revenue/OPEX, dependent KPI unavailability and exclusion of pending values. |
| AC-27 Missing plan | MF-FR-012, MF-FR-021 | MF-BR-013, MF-BR-014 | UC-07 | SRC-17 | TS-19, TS-29 | TS-19 covers absence of an eligible Approved plan; TS-29 covers actual KPI calculation independent of plan availability. |
| AC-28 Ambiguity | MF-FR-012, MF-FR-023 | MF-BR-014 | UC-07 | SRC-17 | TS-19 | The scenario covers ambiguous matching plans and explicit candidate selection; no silent selection. |

| AC-34 Read the supported Exhibition catalogue | MF-FR-001 | MF-BR-001 | UC-01 | SRC-01 | TS-42 | Direct GET list/by-ID coverage; no write operations are asserted. |
| AC-35 Read Revenue records and details | MF-FR-004 | MF-BR-004 | UC-03 | SRC-03 | TS-43 | Exhibition-scoped list, exact record detail, and not-found behavior. |

## Non-functional requirements

| Requirement | Rule(s) | BPMN | Use case | Existing story heading ref | AC | Data entities | Scenario(s) | Traceability assessment |
|---|---|---|---|---|---|---|---|---|
| MF-NFR-001 Access control | MF-BR-020 | All state-changing BPMNs | UC-02–UC-06 | SRC-20 (error handling only; not access control) | — | All mutable financial/import entities | TS-31 | **Gap:** no authentication or authorization. NFR is a future boundary, not implemented. |
| MF-NFR-002 Credential hygiene | — | — | — | — | — | — | TS-31 | **Partial:** environment-variable configuration exists; runtime/deployment secret handling is unverified. |
| MF-NFR-003 Transport protection | — | — | — | — | — | — | TS-31 | **Gap:** deployment transport configuration is not established by local source. |
| MF-NFR-004 Performance | — | — | — | — | — | — | TS-32 | **Gap:** no workload target or performance evidence. |
| MF-NFR-005 Failure and incomplete-data handling | MF-BR-012, 017, 018 | financial-data-import.bpmn; financial-analytics.bpmn | UC-02, UC-07–UC-09 | SRC-17, SRC-18, SRC-20 | AC-03–06, 24–29 | ImportBatch; ImportRow; underlying financial entities | TS-23, TS-24, TS-27, TS-28, TS-29, TS-30 | **Partial/good:** surfaced failure and incomplete states exist; API error-body shape varies by failure source. |
| MF-NFR-006 Data integrity | MF-BR-002, 004, 013, 016 | financial-data-import.bpmn; financial-plan-approval.bpmn | UC-01, UC-02, UC-06 | SRC-02, SRC-05, SRC-12–16 | AC-02–06, 20–22 | All ten entities | TS-02, TS-20, TS-21, TS-22, TS-23, TS-24, TS-25, TS-26, TS-27 | Good domain coverage; migration/operational recovery assurance is not established. |
| MF-NFR-007 Lifecycle-state distinction | MF-BR-006–014 | All workflow BPMNs | UC-02–UC-07 | SRC-04, SRC-08–12, SRC-16–17 | AC-05–28 | Revenue; OperatingExpense; FinancialPlan; ImportBatch; ImportRow; ExpenseAllocation | TS-07, TS-08, TS-09, TS-10, TS-11, TS-12, TS-13, TS-14, TS-15, TS-16, TS-17, TS-18, TS-19, TS-20, TS-21, TS-27, TS-28, TS-29 | Good for documented states; roles and authorization are not enforced. |
| MF-NFR-008 Allocation revision retention | MF-BR-009–011 | shared-expense-allocation.bpmn | UC-05 | SRC-09 | AC-15–19 | ExpenseAllocation; ExpenseAllocationPortion; ExpensePeriodDistribution; ExpensePeriodPortion | TS-13, TS-14, TS-15, TS-16, TS-17 | Good for revision history and precedence; not a full actor-attributed audit ledger. |
| MF-NFR-009 Usability/interpretability | MF-BR-012, 017, 018 | financial-analytics.bpmn | UC-07–UC-09 | SRC-17–19 | AC-24–29 | DTOs and underlying entities | TS-28, TS-29, TS-30 | Partial: intended UI states mapped; no usability study evidence. |
| MF-NFR-010 Accessibility | — | — | — | — | — | — | TS-33 | **Gap:** no accessibility target or completed audit evidenced. |
| MF-NFR-011 Maintainability | — | — | — | — | — | — | TS-32 | **Partial:** typed frontend, layered backend and automated test classes are observed; no maintainability acceptance test is defined. |
| MF-NFR-012 Compatibility | MF-BR-015, 016 | financial-data-import.bpmn | UC-02 | SRC-13–16 | AC-01–06 | ImportBatch; ImportRow | TS-22, TS-23, TS-24, TS-25, TS-26, TS-27 | Partial: supported local stack/workbook shape is known; no formal compatibility matrix. |
| MF-NFR-013 Auditability | MF-BR-007, 010, 013 | revenue-confirmation.bpmn; operating-expense-confirmation.bpmn; shared-expense-allocation.bpmn; financial-plan-approval.bpmn | UC-03–UC-06 | SRC-04, SRC-08, SRC-09, SRC-11 | AC-07–09, 11–21 | Revenue; OperatingExpense; ExpenseAllocation; FinancialPlan | TS-07, TS-08, TS-09, TS-10, TS-11, TS-12, TS-13, TS-14, TS-15, TS-16, TS-17, TS-18, TS-19, TS-20, TS-21 | Partial: evidence/timestamps and allocation revisions exist; actor identity is unavailable. |
| MF-NFR-014 Versioned database migrations | — | — | — | — | — | All entities | TS-32 | **Gap:** Hibernate `ddl-auto:update` is used; formal migration framework not implemented. |
| MF-NFR-015 Machine-readable API specification | — | — | — | SRC-20 (partial error communication only) | — | DTOs | TS-34 | **Gap:** API reference is portfolio documentation; no formal OpenAPI contract evidenced. |
| MF-NFR-016 Privacy/retention | MF-BR-003, 021 | financial-data-import.bpmn; financial-analytics.bpmn | UC-02, UC-07, UC-08 | SRC-02, SRC-17, SRC-18 | AC-29 | All financial entities; browser report configuration | TS-03, 31, 35 | **Partial/gap:** synthetic-only demo disclosure and local saved report configuration are documented; production privacy/retention policy is absent. |

## Saved Reports traceability

Saved Reports are implemented in the Analytics frontend and are now represented by a new reconstructed portfolio requirement, story, use case, ACs and proposed scenarios. This controlled documentation addition is not evidence of Product Owner approval or recovered original requirements.

| Capability | Observed behavior | Existing requirement / rule | BPMN / use case | Story / acceptance criteria | Data entity | Proposed scenario | Traceability status |
|---|---|---|---|---|---|---|---|
| Saved Reports | Frontend stores named configurations in browser `localStorage` (unique ID, name, Exhibition ID, start/end dates, period type, nullable selected plan ID and comparison Exhibition IDs); validates entries and ignores invalid/duplicate data with warnings; supports save/open/rename/delete; opening restores selections. Fresh single-analytics fetch is triggered when tracked inputs change, but is not guaranteed when they remain identical or only comparison selections change. Last-used Analytics configuration is separately held in `sessionStorage`. | MF-FR-025; no new business rule asserted. | UC-10; no dedicated BPMN because this is a frontend configuration workflow. | SRC-21; AC-30–AC-33. | None; browser storage only, no database entity. | TS-36–TS-39; TS-35 remains a broad earlier proposal. | **Configuration management implemented; unconditional fresh fetch is incomplete.** Reconstructed traceability, not PO-approved. Browser-profile-local; no server-side/cross-device synchronization and no financial result snapshots. |

## Coverage summary and limitations

- The matrix contains **41 reconstructed catalogue requirement rows**: 25 functional and 16 non-functional. Existing 40 requirement IDs remain; MF-FR-025 is a new portfolio-local addition, not an approved or historical ID. All are represented in the matrix; this does not mean all are fully traced or implemented.
- Acceptance criteria coverage: all AC-01 through AC-35 map to at least one supported functional requirement, and all 35 have a directly linked proposed test scenario. TS-40 limits AC-08 testing to the implemented state/evidence transition; closed-period accounting treatment remains unresolved. AC-06 has dedicated observed rule MF-BR-022. FR-001 and FR-004 now have direct AC coverage through AC-34 and AC-35. These are traceability links, not execution evidence.
- All **43 proposed scenario identifiers, TS-01 through TS-43**, appear in the scenario catalogue and traceability. No scenario is claimed executed or passed.
- The existing reconstructed story source has 20 topic headings and local handles `SRC-01`–`SRC-20`; the new Saved Reports story is SRC-21. These are portfolio-local subject mappings, not recovered US-01–US-39 identifiers. NFRs generally have no direct story mapping.
- The most material partial/uncovered areas are authentication/authorization, transport and deployment security, period-allocation decision APIs, performance/accessibility targets, formal migrations, formal OpenAPI and actor-attributed audit. Saved Reports now have reconstructed direct traceability, but acceptance remains unverified and is not PO approval.
- Saved Reports remain browser-local configuration persistence with no server persistence or financial result snapshots. Fresh single-analytics fetch is not guaranteed for every open when its tracked inputs do not change.
- `portfolio/business-analysis/02-as-is-to-be/` has now been restored with four reconstructed analyses. Those documents provide a process-analysis reference, not verified organizational evidence.
- The current Scenario B remains distinct from historical Scenario A. All financial demo records are synthetic. Scenario A KPI outputs must not be used to describe current Scenario B completeness.
