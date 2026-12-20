# MesseFlow Portfolio

## Project overview

MesseFlow is an independent, working software prototype for exhibition financial management. It explores how an assumed Event Manager could review Revenue, Operating Expenses (OPEX), Financial Plans, imports and period-based analytics in one application. The portfolio presents the work as a reconstructed Business Analysis / Product Ownership case study supported by a React and TypeScript frontend, Spring Boot backend and PostgreSQL database.

**This is not a verified Messe Berlin internal system or commissioned project.** No Messe Berlin interviews, internal processes, systems, financial records, adoption or business outcomes are claimed. Business roles beyond the Event Manager target-user assumption are reconstructed assumptions, not validated stakeholder assignments. Requirements and identifiers are portfolio-local unless a source is explicitly identified; original approved BR/US/FIN wording has not been recovered.

**All demo financial data is synthetic.** Scenario A is a historical, pre-pending baseline; current Scenario B contains pending expenses and incomplete OPEX. The historical Operating Profit and Financial Plan Achievement must not be presented as current complete results. See the [Demo Guide](05-demo/demo-guide.md) for scenario-specific details.

## Suggested reading order

1. [Product overview and case study](01-product-overview/case-study.md)
2. [Business requirements (BRD)](02-requirements/BRD.md), [Functional Design](02-requirements/functional-design.md), and [User Stories and Acceptance Criteria](02-requirements/user-stories-and-acceptance-criteria.md)
3. [Business Analysis phases 01–07](#business-analysis-documentation)
4. [KPI Dictionary](03-domain-and-data/KPI-dictionary.md), [PO Decision Register](03-domain-and-data/PO-decision-register.md), and [ERD](03-domain-and-data/ERD.mmd)
5. [Architecture](04-technical/architecture.md) and [API Reference](04-technical/API-reference.md)
6. [Demo Guide](05-demo/demo-guide.md)

## Business Analysis documentation

Each phase is a reconstructed portfolio artifact, not evidence of formal stakeholder validation or approval. The AS-IS process is explicitly a hypothesis. The phase documents distinguish implementation observations, assumptions and unresolved questions.

| Phase | Directory | Key documents |
|---|---|---|
| **01 — Foundation** | [01-foundation/](business-analysis/01-foundation/) | [Business Problem Statement](business-analysis/01-foundation/business-problem-statement.md) · [Goals and Objectives](business-analysis/01-foundation/business-goals-and-objectives.md) · [Stakeholder Analysis](business-analysis/01-foundation/stakeholder-analysis.md) · [System Context](business-analysis/01-foundation/system-context.md) |
| **02 — AS-IS / TO-BE** | [02-as-is-to-be/](business-analysis/02-as-is-to-be/) | [AS-IS Process Analysis](business-analysis/02-as-is-to-be/as-is-process-analysis.md) · [TO-BE Process Analysis](business-analysis/02-as-is-to-be/to-be-process-analysis.md) · [Gap Analysis](business-analysis/02-as-is-to-be/gap-analysis.md) · [Pain Points Analysis](business-analysis/02-as-is-to-be/pain-points-analysis.md) |
| **03 — BPMN** | [03-bpmn/](business-analysis/03-bpmn/) | [BPMN Process Catalog](business-analysis/03-bpmn/bpmn-process-catalog.md) · [Financial Data Import](business-analysis/03-bpmn/financial-data-import.bpmn) · [Financial Analytics](business-analysis/03-bpmn/financial-analytics.bpmn) |
| **04 — Requirements** | [04-requirements/](business-analysis/04-requirements/) | [Functional Requirements](business-analysis/04-requirements/functional-requirements-document.md) · [Non-Functional Requirements](business-analysis/04-requirements/non-functional-requirements.md) · [Business Rules](business-analysis/04-requirements/business-rules-catalogue.md) · [Requirements Catalogue](business-analysis/04-requirements/requirements-catalogue.md) |
| **05 — Use Cases and Stories** | [05-use-cases-user-stories/](business-analysis/05-use-cases-user-stories/) | [Use Case Catalogue](business-analysis/05-use-cases-user-stories/use-case-catalogue.md) · [Use Case Specifications](business-analysis/05-use-cases-user-stories/use-case-specifications.md) · [Acceptance Criteria and Edge Cases](business-analysis/05-use-cases-user-stories/acceptance-criteria-and-edge-cases.md) · [Story Traceability](business-analysis/05-use-cases-user-stories/user-story-traceability.md) |
| **06 — Data and Decision Analysis** | [06-data-decision-analysis/](business-analysis/06-data-decision-analysis/) | [Data Dictionary](business-analysis/06-data-decision-analysis/data-dictionary.md) · [Data Flow Diagrams](business-analysis/06-data-decision-analysis/data-flow-diagrams.md) · [Decision Tables](business-analysis/06-data-decision-analysis/decision-tables.md) · [KPI and Data Analysis](business-analysis/06-data-decision-analysis/kpi-and-data-analysis.md) |
| **07 — Requirements Management and Validation** | [07-requirements-management-validation/](business-analysis/07-requirements-management-validation/) | [Traceability Matrix](business-analysis/07-requirements-management-validation/requirements-traceability-matrix.md) · [Requirements Validation](business-analysis/07-requirements-management-validation/requirements-validation.md) · [Test Scenarios](business-analysis/07-requirements-management-validation/test-scenarios.md) · [Risk Register](business-analysis/07-requirements-management-validation/risk-register.md) · [Quality Review](business-analysis/07-requirements-management-validation/requirements-quality-review.md) |

## Prototype scope at a glance

- Read-only exhibition catalogue with stable database identity and synthetic-data indicators.
- Revenue and OPEX review, pending/confirmed distinctions and supported evidence-based confirmation workflows.
- Shared OPEX allocation proposal and decision history; period-allocation history is readable, but public period-allocation proposal/decision operations are unavailable.
- Financial Plan review, Draft-to-Approved workflow and explicit handling of matching or ambiguous plans.
- Four-sheet `.xlsx` import with preview, row validation, supported correction/exclusion, batch confirmation and cancellation.
- Backend-calculated analytics and exhibition comparison with completeness, warnings and exclusions; the frontend displays returned metrics and charts.
- Dashboard, shared exhibition/reporting context and browser-local Saved Reports configuration.

## Selected application screenshots

These screenshots are snapshots of synthetic demo data. The Dashboard image is the historical baseline Scenario A; the OPEX and Analytics images show the later pending Scenario B.

![Dashboard with the historical March 2027 baseline KPIs for Demo Exhibition A](assets/screenshots/dashboard/dashboard-baseline-march-2027.png)
*Historical Scenario A snapshot: complete March KPI cards, including €33,200 Operating Profit and 94.86% Financial Plan Achievement. These are not current Scenario B results.*

![Excel Import preview with validated Revenue rows](assets/screenshots/excel-import/excel-import-revenue-preview.png)
*Import preview showing validated synthetic Revenue rows and their persisted record IDs.*

![Operating Expenses summary showing pending amounts](assets/screenshots/operating-expenses/operating-expenses-current-pending-summary.png)
*Current Scenario B snapshot: €40,050 confirmed eligible OPEX, €1,200 pending confirmation and €800 pending allocation.*

![Analytics KPI overview with incomplete Operating Expenses](assets/screenshots/analytics/analytics-kpi-pending-workflow.png)
*Current pending-workflow snapshot: Revenue remains available, while incomplete OPEX makes Operating Profit and plan achievement unavailable.*

## Important limitations

Workflow endpoints are unauthenticated and have no role enforcement; the prototype is suitable only for controlled local/demo use. It is not production-ready. Other limitations include a fixed workbook mapping, no public period-allocation decision API, no formal OpenAPI specification and no versioned database migration framework in the current MVP.

The portfolio does not claim measured benefits, user adoption, a production deployment or use of real Messe Berlin data. See the technical documentation and Demo Guide for details.
