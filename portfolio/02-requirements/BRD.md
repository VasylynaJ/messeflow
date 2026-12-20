# MesseFlow — Business Requirements (Portfolio Reconstruction)

**Document status:** Reconstructed portfolio version; not the recovered or approved original BRD
**Product:** MesseFlow exhibition financial management prototype
**Primary user:** Event Manager

## Source and traceability note

The inspected workspace contains the working prototype, its Phase 1 portfolio overview and a short workflow security note. It does not contain the historical BRD, Functional Design, User Stories, KPI Dictionary or PO Decision Register. The original wording and the mapping of requirements to **BR-01–BR-33** and stories to **US-01–US-39** therefore cannot be verified.

This document reconstructs the portfolio-level business scope from user decisions available in the project conversation and from observable implementation behavior. It does not claim that every statement below was formally approved. Historical BR and US identifiers are intentionally not reassigned. Where a statement is based on code rather than a recoverable decision, it is labeled as an implementation observation.

### Evidence labels

- **Established project decision:** a product direction explicitly provided in the project conversation.
- **Observed implementation:** behavior verified in the current application source and APIs; this label does not by itself establish prior Product Owner approval.
- **Portfolio framing:** context used to explain the prototype, not a result of user research or a claim about a real organization.

## Executive summary

MesseFlow is a working portfolio prototype exploring how an Event Manager can review exhibition Revenue, Operating Expenses and Financial Plans together. It provides a fixed exhibition catalogue, a controlled Excel workbook import workflow, confirmation and approval transitions, and period-based analytics that distinguish confirmed values from pending or incomplete data.

The prototype is independent and is not connected to Messe Berlin internal systems. All demo financial records and workbook values are synthetic. No customer adoption, production use or quantified business benefit is claimed.

## Business context and problem statement

**Portfolio framing:** Exhibition financial review can require looking across operational financial records and a plan for a selected exhibition and reporting period. A management view should make it clear which values are confirmed, which remain pending, and when incomplete source data prevents a reliable total.

MesseFlow demonstrates one possible workflow for bringing supported workbook data into a catalogue, reviewing records, confirming eligible financial items and comparing resulting actuals with a Financial Plan. This is a prototype problem framing, not a verified description of Messe Berlin's current processes or systems.

## Product objective and user

### Objective

Demonstrate an end-to-end exhibition financial management workflow in which imported data retains exhibition identity and synthetic-data classification, financial confirmation remains distinct from import confirmation, and analytics communicates completeness rather than silently treating missing data as zero.

This objective describes the delivered prototype scope. It does not assert measurable business outcomes.

### Primary target user

**Event Manager.** The product context and user role were specified for the portfolio. The workspace contains no research evidence, persona study or usability validation; the persona should be treated as a design assumption.

## MVP scope

### Included in the working prototype

- Read access to a supported catalogue of ITB Berlin, Demo Exhibition A and Demo Exhibition B.
- Exhibition-scoped Revenue and Operating Expense review, including period summaries and transaction details.
- Evidence-backed confirmation workflows for eligible pending Revenue and OPEX.
- Shared OPEX allocation proposal, decision and revision-history APIs for the supported shared-allocation flow.
- Financial Plan review, matching information and Draft-to-Approved transition.
- Controlled `.xlsx` import for the implemented four-sheet workbook mapping, including preview, validation, supported corrections, exclusion, batch confirmation and cancellation.
- KPI analytics for one exhibition and period, and a multi-exhibition comparison response with completeness and comparability information.
- Dashboard, catalogue and financial workflow pages in the React frontend.

### Outside the MVP

- Authentication, roles and authorization policies.
- Public Exhibition catalogue creation, editing or deletion.
- Ordinary direct create/edit/delete endpoints for Revenue, OPEX or Financial Plans.
- Workbook template generation or additional workbook mappings.
- Full public period-allocation proposal and decision management.
- Production migration management, operational monitoring and production deployment.
- Claims of internal Messe Berlin integration, validated user needs, adoption or quantified savings/revenue impact.

The detailed technical limitations are documented in the [case study](../01-product-overview/case-study.md) and [workflow security note](../../WORKFLOW-API-SECURITY.md).

## Business requirements reconstructed from available context

The statements below are unnumbered because their historical BR identifier mapping cannot be substantiated.

### Exhibition identity and catalogue

- **Established project decision:** the MVP supports exactly three catalogue entries: ITB Berlin, Demo Exhibition A and Demo Exhibition B.
- **Established project decision:** the generated database ID is the immutable internal identity used for financial relationships; catalogue codes remain stable technical identifiers and are not editable through the public catalogue API.
- **Established project decision:** preserve the existing ITB Berlin record with ID 1; do not delete catalogue history or expose deletion in the MVP API.
- **Established project decision:** event dates are not required for the catalogue MVP. Financial service dates and Financial Plan periods are separate concepts.
- **Established project decision:** Demo Exhibition A and B are marked as demo exhibitions. Synthetic financial-data classification is explicit and inherited by financial records from their Exhibition.

### Controlled financial data entry and lifecycle

- **Established project decision:** Revenue, OPEX and Financial Plan data enter through the controlled workbook import process; ordinary public CRUD and financial-record deletion are outside the MVP.
- **Established project decision:** imported Transaction IDs remain immutable after import confirmation. Customer and Partner remain separate fields. An import cannot override an Exhibition's synthetic-data classification.
- **Observed implementation:** the workbook identifies the Exhibition using its catalogue code and exact catalogue name. The database relationship uses the Exhibition ID.
- **Observed implementation:** import batch confirmation records selected valid rows; it does not confirm the resulting Revenue or OPEX records. Imported Revenue and ordinary OPEX begin pending financial confirmation, while imported Financial Plans begin as Draft.
- **Observed implementation:** duplicate and conflicting financial identifiers are reported distinctly, and existing financial records are not overwritten.

### Confirmation, approval and allocation

- **Observed implementation:** Revenue and OPEX have separate confirmation transitions. Evidence is required, and invalid or repeated transitions return a conflict response.
- **Observed implementation:** Refund and Correction rows carry original-transaction references and a correction reason. Closed-period adjustments use a separate pending-review/confirmation path in Revenue.
- **Observed implementation:** Financial Plans must be Draft before approval. Only Approved plans can be considered by analytics.
- **Observed implementation:** shared OPEX allocation uses explicit driver/portion data, validates allocation and reconciliation rules in the domain service, and retains revisions and decision status. The prototype does not expose a complete public workflow for period allocations.

### Analytics and reporting

- **Observed implementation:** confirmed eligible values are separated from pending values. Pending records do not contribute to final confirmed totals.
- **Observed implementation:** missing or incomplete data is represented as incomplete or unavailable, not silently converted to zero. Operating Profit is not final when required Revenue or OPEX is incomplete.
- **Observed implementation:** only matching Approved Financial Plans are eligible for plan analytics. Multiple matching plans remain ambiguous until an eligible plan is explicitly selected.
- **Observed implementation:** analytics is exhibition-scoped and period-scoped. Comparison responses retain completeness and comparability warnings and any exclusions returned by the backend.
- **Established project decision:** synthetic financial data must remain identifiable in the UI and API.

## Business concepts and terms

| Term | Meaning in this prototype |
|---|---|
| Exhibition ID | Generated database identity used for internal relationships and API scope. |
| Exhibition code | Stable catalogue identifier, also used by the workbook's Exhibition ID column. |
| Service dates | Start and end dates associated with Revenue or OPEX service activity. |
| Plan period | Start and end dates associated with a Financial Plan; distinct from Exhibition event dates. |
| Import batch confirmation | Finalizes selected valid workbook rows into records; it does not confirm financial records. |
| Financial confirmation | A separate evidence-backed transition making eligible Revenue or OPEX confirmed. |
| Synthetic financial data | Demo/test financial records that do not represent actual Messe Berlin financials. |

## Success measures and constraints

The prototype has no agreed or measured business outcome metrics. Its observable delivery criteria are workflow and data-integrity behaviors: preserve exhibition identity, avoid overwriting existing records, separate pending from confirmed values, respect plan status/ambiguity, and disclose synthetic data. These are prototype criteria, not evidence of user adoption or business value.

## Open traceability gaps

- Recover the original approved BRD and map this reconstruction to BR-01–BR-33 only after comparing the source wording.
- Recover the approved PO Decision Register to determine which implementation observations are approved decisions and which remain proposals or open questions.
- Recover the approved KPI Dictionary before claiming formal formula traceability.
- Confirm whether the assumed Event Manager persona and the portfolio problem framing reflect approved product discovery.
