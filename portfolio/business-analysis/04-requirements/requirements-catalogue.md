# MesseFlow — Consolidated Requirements Catalogue

**Status:** Reconstructed portfolio catalogue, not recovered or signed off. MF-FR and MF-NFR IDs are newly assigned and are not historical BR/US/FIN mappings. Priorities are proposals.

## Functional requirements

Detailed actors, preconditions, behavior and exceptions are in the [Functional Requirements Document](functional-requirements-document.md).

| ID | Requirement summary | Source/rationale | Proposed priority | Status |
|---|---|---|---|---|
| MF-FR-001 | Read supported catalogue and records. | Project decisions/controller. | Must—workflow context. | Implemented |
| MF-FR-002 | Stable DB identity and workbook code. | Project decisions/entity mapping. | Must—referential integrity. | Implemented |
| MF-FR-003 | Identify demo/synthetic data and inherit classification. | Project decisions/entities. | Must—truthful disclosure. | Implemented |
| MF-FR-004 | Read Revenue/details; no ordinary CRUD. | Revenue API/UI and scope. | Must—MVP review. | Implemented |
| MF-FR-005 | Date-range Revenue summary with pending/completeness. | Revenue service/KPI reconstruction. | Must—correct actuals. | Implemented |
| MF-FR-006 | Evidence-backed Revenue confirmation. | Service/workflow direction. | Must—controlled state. | Implemented; unauthenticated |
| MF-FR-007 | Read OPEX, summaries, details and allocation history. | OPEX API/UI. | Must—review expenses. | Implemented |
| MF-FR-008 | Evidence-backed OPEX confirmation separate from allocation. | OPEX service/direction. | Must—controlled actuals. | Implemented; unauthenticated |
| MF-FR-009 | Propose shared allocation with supported drivers. | Allocation API/service. | Must—shared expense workflow. | Implemented |
| MF-FR-010 | Confirm/reject eligible allocation proposal. | Allocation service/API. | Must—shared flow completion. | Implemented; unauthenticated |
| MF-FR-011 | Latest revision controls current summary. | Service/revision investigation. | Must—avoid stale amounts. | Implemented |
| MF-FR-012 | Resolve exact matching Approved plans; preserve ambiguity. | Plan resolver/analytics. | Must—KPI correctness. | Implemented |
| MF-FR-013 | Approve only Draft plans. | Plan service/API. | Must—lifecycle. | Implemented; unauthenticated |
| MF-FR-014 | Preserve plan period/amount rules and backend planned profit. | Importer/plan service. | Must—plan integrity. | Implemented |
| MF-FR-015 | Upload supported four-sheet .xlsx preview. | Import service/UI. | Must—controlled entry. | Implemented |
| MF-FR-016 | Validate/classify rows; prevent silent overwrite. | Import service/decisions. | Must—safe import. | Implemented |
| MF-FR-017 | Correct supported invalid-row fields. | Correction allowlist. | Should—resolve fixable errors. | Implemented |
| MF-FR-018 | Exclude eligible rows. | Import workflow. | Should—selective review. | Implemented |
| MF-FR-019 | Confirm valid rows/cancel batch with financial states preserved. | Import direction/service. | Must—distinct state transitions. | Implemented |
| MF-FR-020 | Request analytics by exhibition and supported period. | API/period rules. | Must—report context. | Implemented |
| MF-FR-021 | Apply calculation eligibility/completeness. | Analytics service/KPI reconstruction. | Must—avoid misleading values. | Implemented |
| MF-FR-022 | Compare exhibitions with warnings/exclusions. | Comparison endpoint. | Should—cross-exhibition analysis. | Implemented |
| MF-FR-023 | Display backend-fed metrics/charts and explicit plan choice. | Frontend/service contract. | Must—faithful presentation. | Implemented |
| MF-FR-024 | Dashboard follows selected exhibition/report period. | Dashboard/API integration. | Must—overview. | Implemented |
| MF-FR-025 | Save and manage named Analytics configurations in browser-local storage; opening restores configuration and requests fresh backend analytics when tracked inputs change. | Observed frontend behavior; reconstructed portfolio requirement, not PO-approved. | Should—configuration reuse. | Partially implemented—same-input/comparison-only open may not refresh single analytics |

## Non-functional requirements

Evidence and qualifications are in [Non-Functional Requirements](non-functional-requirements.md).

| ID | Requirement/quality constraint | Source/rationale | Proposed priority | Status |
|---|---|---|---|---|
| MF-NFR-001 | Access control required before public/untrusted exposure. | No current auth; security boundary. | Must before production; deferred in MVP. | Current limitation/future |
| MF-NFR-002 | No tracked DB password; runtime env required. | Application config. | Must—credential hygiene. | Config observed; runtime unverified |
| MF-NFR-003 | Set transport protections per deployment. | Topology unknown. | Must before external deployment. | Proposed/unverified |
| MF-NFR-004 | Measure performance with defined workload. | No target or test evidence. | Should before scale decision. | Unverified |
| MF-NFR-005 | Surface failures; preserve null/incomplete semantics. | API/UI behavior. | Must—financial trust. | Implemented; operations SLO unverified |
| MF-NFR-006 | Preserve identity, uniqueness and controlled entry. | Entities/import. | Must—integrity. | Implemented |
| MF-NFR-007 | Keep lifecycle and completeness states distinct. | Domain/analytics rules. | Must—financial correctness. | Implemented |
| MF-NFR-008 | Retain allocation revisions and precedence. | Service/entities. | Must—traceability. | Implemented; not full audit ledger |
| MF-NFR-009 | Show selected scope, pending and completeness. | Frontend pages. | Must—interpretability. | Implemented; usability unverified |
| MF-NFR-010 | Establish and test accessibility target. | No audit evidence. | Should. | Proposed/unverified |
| MF-NFR-011 | Maintain typed API and service separation. | Architecture. | Should—maintainability. | Structure observed |
| MF-NFR-012 | Declare/test supported runtime and workbook. | Build/config/importer. | Must for local prototype. | Partially observed; matrix absent |
| MF-NFR-013 | Retain transition evidence/timestamps without false actor attribution. | Domain fields; no auth. | Should. | Partial |
| MF-NFR-014 | Versioned DB migrations before production. | Hibernate ddl-auto update; no migration framework. | Must before production. | Not implemented |
| MF-NFR-015 | Machine-readable API contract for external integration. | No OpenAPI found. | Could. | Not implemented |
| MF-NFR-016 | Privacy/retention controls before real data. | Synthetic scope; policy unknown. | Must before real data. | Unverified/proposed |

## Traceability limits

Original approved BR-01–33, US-01–39 and FIN-01–15 wording, mappings, priorities and approval records are unavailable. This catalogue does not assign or reconstruct those IDs. Technical pointers are the backend source tree, frontend source tree, existing portfolio requirements/domain/technical documents and BPMN models.
