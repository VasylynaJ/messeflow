# MesseFlow — TO-BE Process Analysis

**Document status:** Reconstructed target process based on the implemented local/demo MVP. It describes prototype behavior and assumed user tasks, not an approved organizational process or a production Messe Berlin design. Human roles are not authenticated or enforced by the application.

## Objective and actors

The target workflow gives an assumed Event Manager a single exhibition-and-period context for reviewing imported and confirmed financial data, plans, analytics and completeness. Workbook preparer, Revenue reviewer, expense reviewer, allocation proposer/reviewer and plan approver are assumed task roles; one person may perform several tasks. Their separation is not implemented.

## Target workflow

| Stage | User / system activity | Input and output | Capability status and references |
|---|---|---|---|
| 1. Establish exhibition context | User reads the fixed exhibition catalogue and selects an exhibition. The application uses the generated database ID for internal financial relationships; workbook rows use the catalogue code and name. | Input: catalogue selection. Output: exhibition context with demo/synthetic classification where applicable. | **Implemented.** `MF-FR-001`–`003`, `UC-01`; Exhibition and import identity rules in `MF-BR-001`–`003`. No public catalogue CRUD. |
| 2. Upload and preview workbook | Preparer uploads the supported `.xlsx` with exactly `Exhibition`, `Revenue`, `Operating Expenses`, `Financial Plan` sheets. The service validates the catalogue match, headers, cells and rows and creates a preview batch. | Input: workbook. Output: batch status, row statuses, errors and available identifiers. | **Implemented.** `MF-FR-015`–`016`, `UC-02`, `AC-01`–`03`; [financial-data-import.bpmn](../03-bpmn/financial-data-import.bpmn). No template-generation endpoint or additional mapping. |
| 3. Review, correct or exclude rows | Preparer reviews `VALID`, `INVALID`, `DUPLICATE`, `CONFLICT` and `EXCLUDED` states. Only supported fields on eligible invalid rows can be corrected; eligible rows can be excluded. | Input: preview and correction/exclusion request. Output: revalidated row state and errors. | **Implemented.** `MF-FR-016`–`018`, `UC-02`, `AC-03`–`04`. No automatic correction or silent overwrite. |
| 4. Confirm or cancel import batch | Preparer selects valid rows for batch confirmation or cancels an open batch. | Input: selected valid row IDs or cancellation. Output: batch state and created IDs where returned. | **Implemented.** `MF-FR-019`, `UC-02`, `AC-05`–`06`. Batch confirmation is not financial confirmation: imported Revenue/OPEX stays pending; imported plans start Draft. |
| 5. Review and confirm Revenue | Assumed reviewer reads records and period summary. For an eligible pending record, the caller supplies evidence to the supported confirmation route. Refund/Correction closed-period review uses its distinct route when eligible. | Input: record ID, supported transition and evidence. Output: record state and summary effect. | **Implemented, unauthenticated.** `MF-FR-004`–`006`, `UC-03`, `AC-07`–`10`; [revenue-confirmation.bpmn](../03-bpmn/revenue-confirmation.bpmn). No ordinary public Revenue CRUD. |
| 6. Review and confirm OPEX | Assumed reviewer checks expense, evidence, period and allocation state; an eligible pending expense may be confirmed. Expense confirmation does not confirm its allocation. | Input: expense ID, evidence and existing allocation/period context. Output: expense transition; summary may remain pending/incomplete. | **Implemented, unauthenticated.** `MF-FR-007`–`008`, `UC-04`, `AC-11`–`14`; [operating-expense-confirmation.bpmn](../03-bpmn/operating-expense-confirmation.bpmn). |
| 7. Propose and decide shared allocation | Assumed proposer submits an expense, supported driver and destination values. The service validates, calculates portions or records `PENDING_ALLOCATION`. An eligible latest proposal can be confirmed or rejected through supported operations. | Input: source expense, driver, destinations and values; later decision. Output: retained revision, portions/status and history. | **Shared allocation flow implemented, unauthenticated.** `MF-FR-009`–`011`, `UC-05`, `AC-15`–`19`; [shared-expense-allocation.bpmn](../03-bpmn/shared-expense-allocation.bpmn). Latest revision takes precedence. **Period-allocation history is readable, but public proposal/confirm/reject operations are unavailable.** |
| 8. Review and approve Financial Plan | Assumed approver reads a plan and may request Draft-to-Approved transition. | Input: plan database ID. Output: status transition or validation/conflict result. | **Implemented, unauthenticated.** `MF-FR-012`–`014`, `UC-06`, `AC-20`–`23`; [financial-plan-approval.bpmn](../03-bpmn/financial-plan-approval.bpmn). No plan CRUD. |
| 9. Request analytics and compare | User selects exhibition(s), exact date boundaries, period type and, if necessary, an eligible matching plan. Backend returns actuals, pending values, completeness, planned-vs-actual/deviations, warnings and comparison exclusions. Frontend renders returned values/charts. | Input: exhibition IDs, period, optional explicit plan selection. Output: KPI/plan DTOs and status-bearing comparison. | **Implemented.** `MF-FR-020`–`023`, `UC-07`–`08`, `AC-24`–`29`; [financial-analytics.bpmn](../03-bpmn/financial-analytics.bpmn). Incomplete inputs do not become zero; ambiguous plans are not silently selected. |
| 10. Review Dashboard | Dashboard uses the active exhibition and shared reporting-period context and requests analytics from the backend. | Input: shared exhibition/period context. Output: overview and completeness states. | **Implemented.** `MF-FR-024`, `UC-09`; the Dashboard behavior is part of the analytics process boundary. |

## Target business rules

- Confirmed totals include only financially confirmed eligible records. Pending values remain separate; null is not numeric zero.
- Operating Profit is available only when both Revenue and OPEX are complete. Financial Plan Achievement requires complete actual Operating Profit and an eligible plan.
- Only Approved plans for the same exhibition and exact start/end boundaries qualify. Multiple matching plans remain ambiguous until explicitly selected.
- Import batch confirmation does not confirm Revenue/OPEX or approve plans.
- Shared allocation decision state is separate from expense confirmation. The latest allocation revision is authoritative; older revisions remain historical and are not used as fallback when the latest is pending/null.
- Synthetic status is inherited from the exhibition and remains visible. All demo financial records are synthetic.

These rules are reflected in reconstructed portfolio-local `MF-BR-*` entries and observed implementation. Their original approved BR/FIN wording was not recovered.

## Capabilities not provided by the MVP

- Authentication, authorization, user/role administration and actor-attributed approval controls.
- Public proposal/confirmation/rejection operations for period allocation (only history reads are exposed).
- Ordinary public create/edit/delete for exhibitions, Revenue, OPEX or plans; workbook import is the controlled financial-entry workflow.
- Workbook template download, alternate workbook layouts, external accounting/ERP integrations, multi-currency conversion and production deployment controls.
- Frontend financial formula calculations; KPI values are backend-fed.

These are **observed scope boundaries**, not proposed features that should be treated as approved. Any future additions require a separate product decision and requirements update.

## Demo state boundary

All demo financial data is synthetic. Historical **Scenario A** is the pre-pending baseline: Revenue €73,250, confirmed OPEX €40,050, Operating Profit €33,200, planned Operating Profit €35,000 and achievement 94.86%. Current **Scenario B** has confirmed OPEX €40,050, pending confirmation €1,200 and pending allocation €800; expense IDs 78 and 79 remain pending confirmation and allocation ID 28/revision 3 remains proposed and unconfirmed. Scenario B OPEX is incomplete; current Operating Profit and Financial Plan Achievement are unavailable/incomplete. Scenario A is not the current complete analytics result.

## Related artifacts

- [BPMN catalog](../03-bpmn/bpmn-process-catalog.md) and six BPMN models describe the workflows above.
- [Functional Requirements Document](../04-requirements/functional-requirements-document.md), [business rules catalogue](../04-requirements/business-rules-catalogue.md), [use-case catalogue](../05-use-cases-user-stories/use-case-catalogue.md), [acceptance criteria](../05-use-cases-user-stories/acceptance-criteria-and-edge-cases.md), and [API Reference](../../04-technical/API-reference.md) provide detailed traceability and contracts.
- [KPI and Data Analysis](../06-data-decision-analysis/kpi-and-data-analysis.md) explains formulas and scenario completeness.

No original BR, US or FIN identifiers are introduced here.
