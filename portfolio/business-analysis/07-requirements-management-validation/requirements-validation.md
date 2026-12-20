# MesseFlow — Requirements Validation Review

**Purpose:** Assess the quality of the reconstructed portfolio requirements against available documents and observed implementation. This is not stakeholder validation, approval, production certification or a claim that the original requirements baseline was recovered.

## Validation method and evidence boundary

Reviewed the Phase 1–6 portfolio artifacts, actual backend/frontend source references represented in the technical documentation, the current scenario descriptions, and available automated test class names under `src/test/java`. No tests were executed as part of this document. The `portfolio/business-analysis/02-as-is-to-be/` directory and its four expected documents are present. Their process descriptions remain reconstructed and are not independently validated against organizational evidence. No interviews, workshops, organizational process evidence, original signed BRD, or original BR/US/FIN wording were available in the accessible portfolio sources.

Ratings: **Adequate** means reasonably documented for a reconstructed prototype; **Partial** means evidence or specificity is incomplete; **Gap** means no adequate artifact or implementation evidence was found.

## Quality assessment

| Quality dimension | Assessment | Confirmed evidence / observation | Defect, ambiguity or recommendation |
|---|---|---|---|
| Completeness | Partial | Phase 4 contains MF-FR-001–025 and MF-NFR-001–016; modules include catalogue, Revenue, OPEX/allocation, plans, import, analytics, Dashboard and browser-local Saved Reports. | MF-FR-025 and its story/AC trace are reconstructed from observed behavior, not PO-approved. Unconditional fresh analytics fetch on every saved-report open has a confirmed gap. Period-allocation decision operations are not publicly available. |
| Consistency | Mostly adequate, with material caveats | Portfolio distinguishes batch confirmation from financial confirmation, Draft from Approved plans, confirmed from pending values, and historical Scenario A from current Scenario B. Backend-fed charts are described without frontend formula ownership. | Keep Scenario A figures labeled historical/pre-pending. Current Scenario B OPEX is incomplete; its Operating Profit and Financial Plan Achievement may be unavailable. A missing numeric pending amount must not be interpreted as proof no record exists. |
| Clarity | Partial | Use cases and ACs express main paths and key outcomes in local IDs; null/incomplete and latest-allocation-revision precedence are described. | Actor labels such as “reviewer” and “approver” are assumed. Some exact API error body contracts vary by error source. Workbook mapping is implementation-specific and should be checked against the current importer when it changes. |
| Feasibility | Adequate for local prototype; not established for production | The implemented local React/Vite, Spring Boot and PostgreSQL stack supports the documented workflows; service tests/integration tests exist in source. | Production operation is not established: no authentication/authorization, formal migration framework or deployment topology/security evidence. Do not treat feasibility for local demonstration as production readiness. |
| Testability | Partial to adequate | AC-01–AC-33 and TS-01–TS-39 are documented as proposed scenarios; backend test classes exist for several financial workflows. | ACs and scenarios are reconstructed; this update does not execute them. Frontend automated test coverage is not evidenced. Several NFRs lack measurable targets. |
| Traceability | Partial | 25 FRs and 16 NFRs are catalogued; 20 existing reconstructed story headings retain local SRC handles, with new portfolio-local SRC-21; 10 use cases and 6 BPMN models exist. | SRC handles are not original US IDs. No original BR/US/FIN mapping is recovered. Phase 2 process descriptions remain reconstructed, not verified organizational facts. Some NFRs have no direct story/AC/test mapping. Saved Reports now have reconstructed direct traceability, not PO approval. |

## Confirmed implementation facts relevant to validation

- The exhibition catalogue is read-only through the public MVP API; internal database ID is the financial relationship identity, and stable exhibition codes identify workbook rows.
- Import uses the implemented four-sheet workbook flow and distinguishes batch confirmation from resulting Revenue/OPEX confirmation and plan approval.
- Revenue/OPEX transitions and plan approval are exposed through workflow endpoints without authentication or role enforcement.
- Shared allocation revisions are retained; the latest revision controls the current summary and does not fall back to an older numeric proposal when the latest revision is incomplete.
- Analytics receives backend calculations. Incomplete Revenue or OPEX prevents a complete Operating Profit; Financial Plan Achievement requires complete actual Operating Profit and eligible plan resolution. Multiple matching approved plans are not silently resolved.
- Saved Reports persist configuration locally in browser storage, not financial result snapshots. Opening changed tracked inputs requests fresh analytics, but same-input/comparison-only opens may clear the single-analytics result without refetching.
- Demo financial data is synthetic. Historical Scenario A and current pending Scenario B are distinct states.

## Defects, ambiguities and evidence gaps

1. **Phase 2 source artifacts:** `portfolio/business-analysis/02-as-is-to-be/` contains the four expected process analyses. They support portfolio cross-reference but remain reconstructed hypotheses, not verified organizational evidence.
2. **Reconstructed source baseline:** Existing portfolio requirements/story/decision artifacts are explicitly reconstructed; no recovered original BR-01–33, US-01–39, or exact FIN-01–15 language can be asserted from current sources.
3. **Assumed actors:** Event Manager is a design assumption. Finance Manager, management, workbook preparer/reviewer, allocation proposer/reviewer and plan approver are not verified organizational roles. No permissions are implemented.
4. **Saved Reports acceptance:** MF-FR-025, SRC-21, UC-10 and AC-30–AC-33 now record the observed capability as reconstructed portfolio artifacts. Product acceptance remains unverified; browser-local storage limitations remain, and the same-input/comparison-only open path does not reliably refetch single analytics.
5. **Period allocation:** Read/history capability does not establish a public create/confirm/reject workflow. Keep this gap visible; do not imply shared-allocation endpoints cover it.
6. **Security and operations:** The API is unauthenticated; transport, deployment controls, operational monitoring, backup/recovery targets and privacy/retention policy are not evidenced here.
7. **Error contract:** HTTP outcomes are documented, but exact body shapes are not uniform across all error origins. A stable machine-readable contract is a future recommendation.
8. **NFR testability:** Performance, accessibility, availability and broad compatibility do not have approved quantitative targets or verification evidence.
9. **Test evidence:** Test class files are present, but their existence alone does not establish that the full suite passed in this validation exercise. The scenarios in the companion document are proposed tests, not executed results.

## Recommendations (not approved requirements)

- Maintain a source/evidence register and mark every reconstructed statement and assumed role.
- Seek Product Owner confirmation if the reconstructed Saved Reports requirement is to become an approved product requirement; the current documentation addition does not imply approval.
- Define the access model and deployment boundary before exposing state-changing APIs beyond a local/demo environment.
- Decide whether period-allocation management belongs in scope before specifying its missing public operations.
- Define testable NFR targets only with an agreed workload, deployment context and accessibility/security baseline.
- Keep the scenario-specific demo data state synchronized across guide, KPI dictionary and screenshots.
