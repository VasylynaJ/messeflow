# MesseFlow — AS-IS Process Analysis

**Document status:** Reconstructed current-state hypothesis for a portfolio case study. This is not a verified Messe Berlin process, and no interviews, workshops, observations or internal process documents are claimed. “AS-IS” refers to a plausible financial-review process before the MesseFlow prototype, not an observed organization.

## Purpose and boundary

This analysis describes a possible way an Event Manager and finance colleagues might assemble and review exhibition Revenue, Operating Expenses (OPEX) and a Financial Plan. It is a working hypothesis used to compare with the implemented prototype. The actual current state of any real organization is unknown.

The hypothesis covers workbook preparation, data review, financial confirmation, allocation of shared expenses, plan review and period reporting. It does not assert which software, approvals, accounting controls or handoffs a real organization uses.

## Assumed actors

| Actor | Status | Possible responsibility in the hypothesized process |
|---|---|---|
| Event Manager | Design assumption and portfolio target user; not verified through research | Requests an exhibition-period view and follows up on financial questions. |
| Workbook preparer / data contributor | Assumed role | Collects or prepares Revenue, expense and plan data for review. May be the Event Manager. |
| Finance reviewer / controller | Assumed role | Checks transaction support, period attribution, totals and plan figures. |
| Shared-expense allocator | Assumed role; may be a finance reviewer | Determines how a shared cost should be attributed to exhibitions or periods. |
| Management reviewer | Assumed role | Receives a summary for oversight or decision support. |

These are analytical roles only. No real organizational role allocation, segregation of duties or approval authority has been established.

## Reconstructed process hypothesis

| Step | Assumed activity | Inputs | Output / handoff | Potential problem (hypothesis) |
|---|---|---|---|---|
| 1. Prepare reporting scope | Event Manager identifies exhibition and reporting period; contributors gather relevant transactions and plan figures. | Exhibition identifier, dates, source financial records and plan. | Scope and source material passed to preparer/reviewer. | Different files may use inconsistent exhibition names, IDs or date boundaries. |
| 2. Assemble workbook or records | Preparer consolidates Revenue, OPEX and plan data into a reviewable package. | Transaction IDs, amounts, service dates, counterparties and plan period/values. | Workbook or dataset handed to reviewer. | Missing fields, inconsistent formats or duplicated transaction keys may be difficult to spot. |
| 3. Validate and resolve exceptions | Reviewer checks identifiers, dates, amounts and supporting details; corrections are sent back to the preparer. | Workbook, source evidence and validation feedback. | Corrected data, rejected rows or unresolved questions. | Error feedback may be separated from source rows; changes may not be traceable. This is an assumption, not an observed control failure. |
| 4. Confirm financial records | A finance role checks evidence and decides whether a Revenue or expense is ready to count as actual. | Validated transaction and evidence reference. | Confirmed actual or item pending further review. | A submitted workbook may be mistaken for a financially approved record if the two decisions are not distinguished. |
| 5. Allocate shared costs | An allocator identifies the driver and destinations for shared expenses and obtains any required review. | Expense, allocation basis/driver, destination exhibitions and supporting values. | Allocated portions or unresolved allocation question. | Allocation versions and decisions may be difficult to reconcile; no real practice has been verified. |
| 6. Review plan | A finance/management role checks planned values and period, then treats the plan as available for comparison. | Plan amounts, period and exhibition. | Plan accepted for the relevant analysis or returned for clarification. | Draft or mismatched plans may be compared with actuals if status and period are not visible. |
| 7. Prepare reporting view | Reviewer combines confirmed actuals and eligible plan values for an exhibition and period; exceptions are communicated to the Event Manager or management. | Confirmed records, allocation results, plan and scope. | Period summary, variances, follow-up items and explanations. | Different scopes, pending items or missing data may be mistaken for zero or a complete result. |

The table is a process hypothesis, not a finding that these activities, handoffs or problems occur in Messe Berlin or another organization.

## Potential pain points represented by the hypothesis

- Exhibition identity and reporting boundaries may be inconsistent between source files.
- Import validation and duplicate/conflict review may be manual or difficult to trace.
- Pending confirmation may be confused with financially eligible actuals.
- Shared allocation decisions and revisions may not be easy to reconcile.
- Draft, mismatched or multiple matching plans may create uncertainty in comparisons.
- Missing or incomplete data may be read as zero or as a complete result.
- A summary may omit the context needed to interpret the number: exhibition, period, status, plan resolution and synthetic/data provenance.

These are discovery hypotheses only. They are not verified defects in a real organization.

## Evidence gaps and assumptions

- No real process map, procedure, system inventory, transaction sample or policy document was found for an external organization.
- No stakeholder interview, workshop, shadowing or usability study is claimed.
- Event Manager is the stated design target; finance, preparer, allocator and management roles are assumptions.
- Approval authority, evidence standards, closed-period policies, reporting cadence and materiality thresholds are not established by this analysis.
- The implementation proves what the MesseFlow prototype does, not what a real AS-IS process does.

## Related portfolio artifacts

- [Business problem statement](../01-foundation/business-problem-statement.md) and [stakeholder analysis](../01-foundation/stakeholder-analysis.md) provide the case-study framing and assumption labels.
- [System context](../01-foundation/system-context.md) defines the prototype boundary and external actors.
- [TO-BE process analysis](to-be-process-analysis.md) describes the implemented target workflow.
- [BPMN process catalog](../03-bpmn/bpmn-process-catalog.md) contains reconstructed models of prototype processes, not AS-IS evidence.

No original BR, US or FIN identifiers are assigned by this document.
