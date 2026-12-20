# MesseFlow — Use Case Catalogue

**Status:** Reconstructed portfolio artifact based on the working prototype and accessible portfolio decisions. It is not verified Messe Berlin process documentation. UC identifiers are portfolio-local. Actor roles other than the target-user assumption are not implemented as identity/permission roles.

## Actors

| Actor | Status | Responsibilities represented in these use cases |
|---|---|---|
| Event Manager | Primary target-user assumption in project context | Select exhibition/period; review records, plans, dashboard and analytics; initiate supported confirmation and comparison actions. |
| Workbook preparer | Assumed operational role; may be same person as Event Manager | Upload workbook, inspect preview, correct supported fields, exclude rows and confirm/cancel a batch. |
| Revenue reviewer | Assumed task role; not a system role | Submit evidence for a supported Revenue confirmation. |
| Expense reviewer | Assumed task role; not a system role | Submit evidence for OPEX confirmation and inspect allocation context. |
| Allocation proposer / reviewer | Assumed task roles; may be the same person | Propose a shared allocation and request supported confirmation/rejection. |
| Plan approver | Assumed task role; not a system role | Request Draft-to-Approved Financial Plan transition. |
| MesseFlow application | System actor | Validate requests, persist state, resolve eligibility and calculate analytics. |
| PostgreSQL | Supporting technical system, not a human actor | Persist catalogue, financial and workflow records. |

No actor above represents a verified Messe Berlin job assignment or segregation of duties. Workflow endpoints are unauthenticated.

## Catalogue

| Use case | Name | Primary actor(s) | Goal / outcome | Related functional requirements | BPMN |
|---|---|---|---|---|---|
| UC-01 | Select exhibition and review catalogue | Event Manager | Read supported catalogue and establish exhibition context using the immutable database identity. | MF-FR-001–003 | No dedicated model |
| UC-02 | Import and review workbook | Workbook preparer; application | Upload supported workbook, inspect validation, correct/exclude eligible rows and confirm selected valid records or cancel. | MF-FR-015–019 | [Financial data import](../03-bpmn/financial-data-import.bpmn) |
| UC-03 | Review and confirm Revenue | Event Manager / assumed Revenue reviewer; application | Read Revenue and period summary; confirm an eligible record with evidence through the applicable route. | MF-FR-004–006 | [Revenue confirmation](../03-bpmn/revenue-confirmation.bpmn) |
| UC-04 | Review and confirm Operating Expense | Event Manager / assumed expense reviewer; application | Review OPEX and summary; confirm supported pending expense with evidence while preserving allocation eligibility rules. | MF-FR-007–008 | [Operating Expense confirmation](../03-bpmn/operating-expense-confirmation.bpmn) |
| UC-05 | Propose and decide shared allocation | Assumed allocation proposer/reviewer; application | Create retained shared allocation revision and request supported confirmation or rejection. | MF-FR-009–011 | [Shared expense allocation](../03-bpmn/shared-expense-allocation.bpmn) |
| UC-06 | Review and approve Financial Plan | Event Manager / assumed plan approver; application | Read plan and request Draft-to-Approved transition; understand that approval does not resolve a multiple-plan ambiguity. | MF-FR-012–014 | [Financial Plan approval](../03-bpmn/financial-plan-approval.bpmn) |
| UC-07 | Review exhibition analytics | Event Manager; application | Request backend analytics for exhibition and period; see values only when complete and eligible. | MF-FR-020–021, MF-FR-023 | [Financial analytics](../03-bpmn/financial-analytics.bpmn) |
| UC-08 | Compare exhibitions | Event Manager; application | Compare selected exhibitions and retain warnings, completeness and exclusion reasons. | MF-FR-022–023 | [Financial analytics](../03-bpmn/financial-analytics.bpmn) |
| UC-09 | Review Dashboard | Event Manager; application | View backend-fed overview for selected exhibition and active reporting context. | MF-FR-024 | [Financial analytics](../03-bpmn/financial-analytics.bpmn) |
| UC-10 | Manage saved Analytics configurations | Event Manager (target-user assumption); browser storage | Save, open, rename and delete named Analytics configurations in browser-local storage; opening restores configuration, but a fresh single-analytics request is not guaranteed when its tracked inputs are unchanged. | MF-FR-025 | No dedicated BPMN; this is a frontend configuration workflow, not a financial calculation process. |

## Scope notes

- Import batch confirmation creates selected records; it does not financially confirm Revenue/OPEX. Imported plans start Draft.
- Standard Revenue confirmation and closed-period Refund/Correction confirmation are distinct service transitions.
- OPEX confirmation and allocation confirmation are distinct. Current allocation summaries follow latest-revision precedence; older revisions are history.
- Full period-allocation proposal/decision operations are not publicly available.
- Analytics calculation is backend behavior; frontend display/charting is not a separate calculation use case.
- Saved Reports store configuration only in browser-local storage; they are not server-side, multi-user or cross-device reports.
- All portfolio demo financial data is synthetic. Historical Scenario A must not be conflated with current pending Scenario B (see README and Demo Guide).
- Original BR/US/FIN identifiers and the original approved stories are not available. This catalogue does not claim historical traceability.
