# Stakeholder Analysis

**Document status:** Portfolio reconstruction. Stakeholder roles below are assumptions for analysis unless explicitly identified as verified project facts. No stakeholder interviews or workshops are claimed.

## Context and certainty labels

MesseFlow is an independent working prototype, not a commissioned Messe Berlin initiative. The **Event Manager** is the defined target-user assumption in the project context. The Finance Manager, Management, workbook preparer and technical maintainer are plausible analysis roles, but no evidence confirms that these roles participated in research or represent a real organizational structure.

## Stakeholder groups

| Stakeholder | Identification status | Interests and responsibilities (assumed unless noted) | Information needs | Communication considerations |
|---|---|---|---|---|
| Event Manager | Design assumption; primary target user specified for the portfolio | Review financial position for an exhibition and period; identify pending work; understand performance against plan. | Exhibition context, period, confirmed and pending values, completeness, plan status, comparison warnings. | Use operational language; distinguish an unavailable value from zero and make follow-up state understandable. Validate through scenario walkthroughs rather than assuming familiarity with financial data models. |
| Finance Manager / Controller | Assumed stakeholder role; not verified | Review financial controls, period attribution, transaction status, allocation and plan resolution; potentially provide policy input. | Traceable transaction details, confirmation evidence, allocation history, calculation definitions, period boundaries and exceptions. | Confirm terminology, accounting assumptions and approval expectations with actual finance stakeholders before treating them as policy. |
| Management / Executive reviewer | Assumed stakeholder role; not verified | Consume a concise view of financial performance and material uncertainty; may use comparisons to support oversight. | Headline actual-versus-plan measures, date/exhibition scope, completeness and comparability warnings. | Avoid overstating partial results. Confirm desired decision cadence and materiality thresholds through discovery. |
| Workbook preparer / data contributor | Assumed operational role; not verified | Prepare the supported workbook and resolve invalid or conflicting rows before batch confirmation. | Exact sheet/header rules, row-level errors, duplicate/conflict status, correction allowlist and batch state. | Provide actionable validation feedback; do not imply that batch confirmation financially confirms transactions. |
| Product Owner / Business Analyst | Portfolio project role inferred from case-study purpose; no external stakeholder participation verified | Define scope, document assumptions and decisions, prioritize workflow needs, and maintain traceability between business intent and prototype behavior. | Evidence status, unresolved policy questions, acceptance criteria, implementation constraints and risks. | Separate approved project decisions, reconstructed documentation, observed behavior and proposals. |
| Application/database maintainer | Technical role assumed for local prototype operation | Start and maintain the local application/database, protect credentials, diagnose errors and preserve demo data. | Configuration, endpoint behavior, schema ownership, logs and local-only security boundaries. | Keep secrets out of documentation and screenshots. Treat workflow API as unauthenticated and unsuitable for public exposure. |

## Verified facts versus stakeholder assumptions

**Verified project facts:** the project conversation defines Event Manager as the target user; a working React/TypeScript frontend and Spring Boot/PostgreSQL backend exist; the MVP includes exhibition catalogue, Revenue, OPEX, Financial Plans, controlled Excel Import and Analytics; synthetic data is used; workflow APIs do not implement authentication/authorization.

**Not verified:** that any of the listed roles outside the portfolio's target-user framing have been interviewed, approved, assigned responsibility, or currently perform these tasks in a real business. No organizational chart, RACI, stakeholder list, interview record or workshop output is available in the portfolio evidence reviewed.

## Open stakeholder questions for future discovery

- Who prepares, reviews and confirms each financial record, and what segregation of duties is required?
- What evidence is acceptable for Revenue/OPEX confirmation and how long must it be retained?
- Who owns shared allocation drivers, and who approves a proposed allocation?
- Which reporting periods and plan-selection conventions reflect actual operating practice?
- Which user groups need read-only access, approval rights or audit history?
- What business definition, materiality threshold and interpretation should apply to each KPI and comparison warning?
- What accessibility, language, localization and data-retention requirements apply?

These questions are discovery prompts, not implied requirements or decisions.
