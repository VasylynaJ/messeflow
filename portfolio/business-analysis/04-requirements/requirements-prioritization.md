# MesseFlow — Requirements Prioritization

**Status:** Proposed analytical MoSCoW prioritization for this reconstructed portfolio case study. Not a recovered Product Owner ranking or formal sign-off.

## Method

**Must** is needed to demonstrate current local workflow or avoid misleading financial results. **Should** completes a review capability or supports pre-release validation. **Could** is useful future work not required for this prototype. **Won't in this MVP** is excluded/not delivered, not a promise about later work.

## Must — current demonstrable MVP

| Requirements | Rationale/dependencies | Scope |
|---|---|---|
| MF-FR-001–003 | Catalogue identity and synthetic indicator anchor workbook and financial relationships. | Implemented. |
| MF-FR-004–008 | Reading, period summaries and separate evidence-backed Revenue/OPEX confirmation are core to interpreting actuals. | Implemented; confirmation APIs unauthenticated. |
| MF-FR-009–011 | Proposal/decision and latest-revision precedence prevent stale allocation use; depend on driver inputs and source state. | Shared flow implemented; public period-allocation decisions absent. |
| MF-FR-012–016 | Exact Approved plan resolution and validated import preview protect plan/data integrity; import depends on fixed codes and four-sheet mapping. | Implemented. |
| MF-FR-019–021 | Distinct batch/financial states and completeness-aware analytics are required for credible output. | Implemented. |
| MF-FR-023–024 | UI must show live backend values and current scope without mock metrics. | Implemented. |
| MF-NFR-002, 005–007, 009, 012 | Credential configuration, clear failure/incomplete states, integrity, scope visibility and local compatibility are baseline qualities. | Partly observed; deployment/runtime verification limited. |

**Security qualification:** MF-NFR-001 is Must before any public/untrusted deployment, but authentication/authorization are deferred in this MVP. Current endpoints are suitable only for local/demo boundaries, not production readiness.

## Should — complete review capability or pre-release validation

| Requirements | Rationale/dependencies | Scope |
|---|---|---|
| MF-FR-017–018 | Correction allowlist and exclusion resolve preview rows without uncontrolled mutation. | Implemented. |
| MF-FR-022 | Comparison supports cross-exhibition review; interpretation depends on period and completeness warnings. | Implemented; warnings must remain visible. |
| MF-FR-025 | Browser-local saved Analytics configurations support reuse; depends on valid exhibition/period context and browser storage availability. This is a reconstructed priority, not a PO decision. | Implemented in frontend; no server synchronization or result snapshots. |
| MF-NFR-004, 008–011, 013 | Performance characterization, accessibility/usability checks, maintainable contracts and actor-attributed history improve readiness. | Mostly unverified/proposed; allocation history and evidence timestamps partly observed. |

## Could — future options requiring scope decisions

| Requirement | Rationale/dependency | Scope |
|---|---|---|
| MF-NFR-015 | OpenAPI helps external clients; needs contract ownership. | No formal OpenAPI found. |
| MF-NFR-003 | Transport protection depends on deployment topology. | No production topology specified. |
| MF-NFR-016 | Privacy/retention becomes necessary before real data; requires policy decisions. | No real-data policy evidenced. |

## Won't in this MVP / deferred boundary

| Capability | Rationale/current boundary |
|---|---|
| Authentication, authorization and role administration (MF-NFR-001) | Explicitly deferred; role model and deployment controls unresolved. Not implemented; local/demo only. |
| Public exhibition CRUD/delete or ordinary financial CRUD/delete | Read-only catalogue and controlled import/state workflows preserve identity/history. Not implemented. |
| Public period-allocation proposal/confirm/reject workflow | Allocation history is readable but full public decision workflow is unavailable. |
| Template generation, additional workbook layouts and automatic correction | No endpoint/mapping; automatic edits risk changing financial input. |
| Multi-currency conversion | EUR-only comparison boundary; no conversion model. |
| Production DB migration framework/deployment operations | Local Hibernate schema update is not a release migration process. |
| Frontend KPI formula calculation | Backend is calculation source; frontend displays backend-fed metrics and charts. |

## Dependencies and sequencing

1. Catalogue identity/classification (MF-FR-001–003) anchors import and foreign keys.
2. Workbook validation/preview (MF-FR-015–018) precedes batch persistence; confirmation creates pending Revenue/OPEX and Draft plans (MF-FR-019).
3. Financial confirmation and allocation state (MF-FR-006, 008–011) determine eligible actuals.
4. Plan approval and exact period matching (MF-FR-012–014) determine plan eligibility and may require explicit choice.
5. Analytics/comparison (MF-FR-020–023) depend on domain summaries and preserve null/incomplete states; Dashboard consumes selected exhibition/report period (MF-FR-024).
6. Production readiness requires separate work on authorization, migrations, operations, security, privacy, compatibility and performance; a local build/demo does not establish these.

## Demo snapshot constraint

**Scenario A**, historical before pending expenses: Revenue €73,250, confirmed OPEX €40,050, Operating Profit €33,200, plan Revenue €80,000, plan OPEX €45,000, planned profit €35,000, achievement 94.86%. **Scenario B**, current: confirmed OPEX €40,050, €1,200 pending confirmation and €800 pending allocation; OPEX is incomplete and current Operating Profit/achievement are unavailable or incomplete. All data is synthetic; Scenario A is not a current result.

## Decisions needed before a formal baseline

Recover original BR/US/FIN wording and decision metadata if historical traceability is required; obtain PO confirmation of these proposed priorities; confirm service-observed period-spanning, closed-period and allocation semantics; define deployment/security, performance workload, accessibility target, migration, privacy and real-data policies before production planning.
