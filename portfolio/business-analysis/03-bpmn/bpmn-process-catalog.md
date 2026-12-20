# BPMN Process Catalog

**Document status:** Reconstructed models of the current local/demo MVP. XML uses the BPMN 2.0 Model namespace. Models are descriptive, non-executable diagrams; they are not claims about a real Messe Berlin process.

## Modeling conventions and evidence

- Pools represent a MesseFlow process; lanes distinguish the human workflow participant from application services. Human role assignments (reviewer, preparer, approver, proposer) are assumptions because the MVP has no authentication or role model.
- Sequence flows show order and decision paths inside the modeled process. No cross-organization message flow is shown: the MVP has no external business-system integration. Workbook upload is a file input, not a system-to-system message.
- Service-task labels and state transitions reflect inspected controller/service behavior. These diagrams do not specify implementation-level exceptions beyond documented validation, not-found, conflict, row status and completeness outcomes.
- All demo financial records are synthetic. Scenario A is a historical baseline before pending expense records; Scenario B is the current pending workflow state. They are intentionally distinguished where analytics behavior is modeled.
- The models include no permissions, notifications, external integrations, or actor responsibilities beyond those supported or explicitly labeled as assumed.

## Catalog

| File | Process purpose | Lanes / assumed actors | Main inputs and outputs | Scope boundary |
|---|---|---|---|---|
| [financial-data-import.bpmn](financial-data-import.bpmn) | Upload and preview the currently supported four-sheet `.xlsx`, validate/classify rows, allow supported correction/exclusion, then confirm selected valid rows or cancel. | Workbook preparer/reviewer (assumed); MesseFlow import service. | Input: nonempty workbook with exactly `Exhibition`, `Revenue`, `Operating Expenses`, `Financial Plan`; catalogue code and exact exhibition name; required headers and row data. Output: preview statuses/errors, or confirmed batch and created record IDs where returned. Revenue/OPEX start pending confirmation; plans start Draft. | Does not financially confirm rows, overwrite existing data, create templates or support other workbook layouts. |
| [revenue-confirmation.bpmn](revenue-confirmation.bpmn) | Confirm an eligible pending Revenue row with required evidence, including the separate closed-period adjustment route. | Revenue reviewer (role assignment assumed); Revenue service. | Input: record ID and evidence reference/description. Output: confirmed eligible record or validation/not-found/conflict result. | Standard route accepts `PENDING_CONFIRMATION`; closed-period route accepts Refund/Correction in `PENDING_CLOSED_PERIOD_REVIEW`. No general Revenue CRUD or authorization is modeled. |
| [operating-expense-confirmation.bpmn](operating-expense-confirmation.bpmn) | Confirm an expense in a supported pending confirmation state and preserve the separate summary eligibility check. | Expense reviewer (role assignment assumed); OPEX service. | Input: expense ID and required evidence. Output: confirmation transition or validation/not-found/conflict; summary may remain incomplete/excluded if period or required allocation is unresolved. | Does not imply expense confirmation also confirms an allocation. |
| [shared-expense-allocation.bpmn](shared-expense-allocation.bpmn) | Propose a retained shared-allocation revision and optionally confirm/reject a valid proposal. | Allocation proposer/reviewer (role assignment assumed); OPEX allocation service. | Input: source expense, driver, unique destination exhibitions and driver values. Output: new revision with calculated portions/`PROPOSED`, or `PENDING_ALLOCATION` with null amounts when driver data is incomplete/zero; later decision state. | Latest revision number takes precedence in summaries. Confirm requires latest proposal `PROPOSED` and source expense `CONFIRMED_ELIGIBLE`. Period-allocation decision API is not modeled as available. |
| [financial-plan-approval.bpmn](financial-plan-approval.bpmn) | Review and approve an imported Draft Financial Plan. | Plan reviewer/approver (role assignment assumed); Financial Plan service. | Input: plan database ID and approval request. Output: Draft-to-Approved transition or not-found/conflict. | Only Draft can transition. No authentication, named approver, role permissions, notification or plan CRUD is implemented. Approval does not itself resolve a plan for analytics. |
| [financial-analytics.bpmn](financial-analytics.bpmn) | Calculate exhibition analytics and comparison from domain summaries, preserving completeness and plan ambiguity. | Event Manager (target-user assumption); analytics service and frontend display. | Input: exhibition IDs, exact date boundaries, period type and optional selected plan IDs. Output: backend-fed KPI/plan measures, pending values, completeness, warnings and exclusions; incomplete metrics remain unavailable. | No frontend formula calculation. Comparison requires supported period inputs and returns comparability warnings. Current pending scenario does not have a final Operating Profit or plan-achievement percentage. |

## Diagram previews

### Financial data import

![BPMN diagram showing the MesseFlow financial data import workflow](financial-data-import.svg)

Source: [financial-data-import.bpmn](financial-data-import.bpmn)

### Revenue confirmation

![BPMN diagram showing the Revenue confirmation workflow](revenue-confirmation.svg)

Source: [revenue-confirmation.bpmn](revenue-confirmation.bpmn)

### Operating Expense confirmation

![BPMN diagram showing the Operating Expense confirmation workflow](operating-expense-confirmation.svg)

Source: [operating-expense-confirmation.bpmn](operating-expense-confirmation.bpmn)

### Shared expense allocation

![BPMN diagram showing the shared expense allocation workflow](shared-expense-allocation.svg)

Source: [shared-expense-allocation.bpmn](shared-expense-allocation.bpmn)

### Financial Plan approval

![BPMN diagram showing the Financial Plan approval workflow](financial-plan-approval.svg)

Source: [financial-plan-approval.bpmn](financial-plan-approval.bpmn)

### Financial analytics

![BPMN diagram showing the financial analytics workflow](financial-analytics.svg)

Source: [financial-analytics.bpmn](financial-analytics.bpmn)
## Important state distinction for analytics

**Historical baseline (Scenario A, before pending records):** Revenue €73,250, confirmed OPEX €40,050, Operating Profit €33,200, planned Revenue €80,000, planned OPEX €45,000, planned Operating Profit €35,000, Financial Plan Achievement 94.86%, and Operating Profit variance −€1,800.

**Current pending workflow (Scenario B):** confirmed OPEX €40,050, pending confirmation €1,200, pending allocation €800; expense IDs 78 and 79 remain pending confirmation; allocation ID 28 revision 3 is `PROPOSED` for €800 to Demo A and remains unconfirmed. Demo A March OPEX is incomplete; current analytics can return Operating Profit unavailable/incomplete and plan achievement `ACTUAL_INCOMPLETE`. Do not treat Scenario A figures as current complete results. All figures are synthetic.

## Validation and conformance limitation

The models were checked for XML well-formedness, BPMN namespace presence, unique XML IDs, participant-to-process references, lane flow-node references and sequence-flow source/target references. This is structural validation only. Unless a dedicated BPMN schema validator/modeler is separately reported as used, these checks do not establish full BPMN 2.0 semantic conformance or renderability. All six BPMN files contain BPMN Diagram Interchange (DI) information, including shapes, edges and layout coordinates. This does not establish formal BPMN schema conformance or guarantee visual correctness.
