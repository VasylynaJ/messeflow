# Business Goals and Objectives

**Document status:** Reconstructed portfolio goals for the MesseFlow prototype. These are not verified organizational goals or measured business outcomes.

## Goal statements

| Goal | Intended value | Relationship to the prototype |
|---|---|---|
| G1. Present exhibition financial information in a clear exhibition-and-period context. | Help a reviewer interpret Revenue, OPEX and plans for the requested scope. | Implemented through exhibition selection, reporting-period controls, financial pages and Dashboard/Analytics. |
| G2. Preserve the distinction between imported, pending and confirmed financial data. | Reduce the risk of interpreting unconfirmed records as final actuals. | Implemented through separate import-batch and financial-record transitions, statuses, summaries and completeness states. |
| G3. Support controlled workbook-based data entry for the MVP. | Make supported input visible and reviewable before persistence. | Implemented for the current four-sheet `.xlsx` mapping, preview, validation, supported corrections/exclusions and batch confirmation. |
| G4. Compare actual financial performance with an eligible plan without hiding uncertainty. | Provide a useful period view while preserving plan ambiguity and incomplete data. | Implemented in backend analytics and displayed through frontend metrics/charts; only matching Approved plans are eligible. |
| G5. Make the prototype's synthetic data and security limits explicit. | Avoid misleading portfolio audiences about data provenance or production readiness. | Synthetic flags are represented; documentation discloses that workflow routes are unauthenticated and local/demo only. |

These goals describe the intended portfolio product direction. They should not be attributed to Messe Berlin or another organization without discovery evidence.

## Objectives and proposed success criteria

The targets below are **proposed acceptance measures for a future controlled prototype demonstration**, not results already measured. They assess functional clarity and correctness, not financial benefit.

| Objective | Proposed measurable criterion | How to measure | Current evidence/status |
|---|---|---|---|
| O1. A reviewer can identify the selected exhibition and reporting period. | In a moderated prototype walkthrough, the intended exhibition and exact start/end dates are correctly identified in every observed task. | Task observation and short comprehension check; define sample size before testing. | Shared exhibition context and period-based views are implemented; no user test performed. |
| O2. A reviewer can distinguish confirmed values from pending amounts. | In walkthrough checks, participants do not classify a pending amount as part of the confirmed total and can identify the incomplete state. | Scenario-based questions using current pending data state. | Separate status/summary fields and incomplete indicators are implemented; no usability validation performed. |
| O3. Workbook import is reviewable before records are persisted. | A valid workbook can be uploaded, previewed, and confirmed only after row status review; invalid/conflict rows are not silently persisted or overwritten. | Repeatable API/UI acceptance walkthrough and import audit of returned row states. | Workflow implemented for the current mapping; this document does not assert a new execution or test result. |
| O4. Analytics does not imply a final result when required inputs are incomplete or a plan is ambiguous. | In incomplete and ambiguous scenarios, the UI preserves the backend's unavailable/incomplete state and does not show a fabricated final metric or silently select a plan. | Scenario tests and response/UI inspection. | Backend and frontend behavior is implemented; the current pending scenario demonstrates incomplete OPEX and unavailable Operating Profit/achievement. |
| O5. Portfolio claims remain traceable and honest. | Every public-facing demo figure is labelled synthetic and assigned to the correct baseline or current scenario; limitations are disclosed. | Documentation review before portfolio publication. | Documentation is being reconciled; demo figures are synthetic. |

No numerical target for time saved, cost reduced, revenue increased or adoption is proposed here because there is no baseline or validated business case from which to set one responsibly.

## KPI alignment

The prototype's financial measures support G1 and G4. They are technical/product measures of the modeled financial view, not evidence that the business goals have been achieved.

- **Revenue:** confirmed eligible Revenue within exhibition and reporting-period rules; pending Revenue remains separate.
- **Operating Expenses:** confirmed eligible OPEX; pending confirmation and pending allocation remain separate.
- **Operating Profit:** Revenue minus OPEX only when both inputs are complete.
- **Financial Plan Achievement:** actual Operating Profit relative to an eligible matching Approved plan, subject to backend rules and complete actual data.
- **Planned vs Actual and deviations:** backend-provided comparisons for resolved plans and complete actual values.
- **Completeness and comparability:** indicate when values are incomplete, insufficient or not suitable for direct comparison.

The current verified synthetic Demo A March 2027 state has Revenue €73,250 complete, confirmed OPEX €40,050, pending confirmation €1,200 and pending allocation €800. OPEX is incomplete; current Operating Profit is unavailable/incomplete and plan achievement is `ACTUAL_INCOMPLETE`. The historical pre-pending baseline figures are documented separately in the [Demo Guide](../../05-demo/demo-guide.md). No KPI in this portfolio should be interpreted as a real Messe Berlin result.

## Measurement plan and caveats

Before treating the proposed criteria as a project evaluation, a Product Owner/Business Analyst would need to define participant selection, task scripts, measurement method, acceptance thresholds and data privacy handling. The current prototype has no production telemetry or validated user outcomes. Existing automated tests and API behavior can establish implementation correctness within test scenarios, but not user value or realized business impact.
