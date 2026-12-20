# Business Problem Statement

**Document status:** Reconstructed portfolio analysis for an independent prototype. It is not a commissioned Messe Berlin project or a verified description of Messe Berlin's internal operations.

## Business context

Exhibition financial oversight can involve reviewing Revenue, Operating Expenses (OPEX) and Financial Plans for a specific exhibition and reporting period. A useful view must preserve the context of each figure: its exhibition, service period, confirmation status, plan status and data completeness. In particular, pending records should not be mistaken for confirmed actuals, and incomplete inputs should not be presented as a final result.

MesseFlow is a working portfolio prototype that demonstrates one possible workflow across a fixed exhibition catalogue, controlled workbook import, financial confirmation, plan approval and period-based analytics. The portfolio's intended primary user is an **Event Manager**, a design assumption rather than a persona established through research.

## Problem statement

For an Event Manager who needs to review an exhibition's financial position, financial records and plans may be difficult to interpret as one coherent period view when their exhibition identity, service dates, approval/confirmation state and completeness are not presented together. The portfolio problem hypothesis is that bringing these dimensions into a controlled workflow could make it easier to understand what is confirmed, what remains pending, how actuals compare with an eligible plan, and when the data is insufficient for a reliable result.

This is a product hypothesis used to frame the prototype. The project has no verified evidence about the prevalence or severity of this problem in a real organization.

## Current challenges represented by the prototype

The following are **problem areas modeled by the design**, not findings about an existing Messe Berlin process:

- Financial information may be reviewed across Revenue, OPEX and plan records.
- Workbook inputs may need validation, duplicate/conflict handling and controlled confirmation before they become records.
- Import-batch confirmation and financial-record confirmation are different events.
- Pending confirmation, unresolved shared allocation and incomplete service-period coverage can prevent a final total.
- Multiple matching Approved plans can create ambiguity that should be resolved explicitly.
- A comparison across exhibitions can be misleading if periods or completeness differ.
- Synthetic records used in a prototype need to remain visibly distinguished from real business data.

## Potential business impact

If the modeled needs are confirmed in a real discovery process, a consolidated and status-aware view could support more informed review, reduce ambiguity about the maturity of reported figures, and help users identify follow-up work. These are potential qualitative benefits only. MesseFlow has no measured operational baseline, user adoption evidence, time-savings study or financial-impact measurement; no benefit is claimed as achieved.

## Problem assumptions and evidence gaps

| Item | Status | Evidence or limitation |
|---|---|---|
| Event Manager is the primary target user | Design assumption | Specified as project context; no interviews, observation or usability study are available. |
| Revenue, OPEX and plans should be viewed together by exhibition and period | Product framing / hypothesis | Reflected in prototype modules and analytics; not validated against real operational workflows. |
| Confirmation and completeness should be visible | Product hypothesis and implemented behavior | The application distinguishes confirmed, pending and incomplete data. This proves prototype behavior, not user need or business impact. |
| Workbook is a relevant input route | Scope decision and implemented workflow | A four-sheet `.xlsx` import flow exists; no source-system integration or process-volume evidence is available. |
| The system could improve review quality or speed | Unverified hypothesis | No baseline, pilot, task-time measurement or production usage data exists. |
| Finance Manager and Management participate in review | Stakeholder assumptions | These roles are plausible for analysis but are not established by interviews or project records. |
| Business policies for all edge cases are settled | Not established | The prototype implements documented rules, but historical approved requirements and original decision wording are not fully recoverable. |

## Boundary of this statement

The business context is deliberately framed as a portfolio case study. MesseFlow is independent, is not affiliated with Messe Berlin, uses no internal Messe Berlin systems or financial records, and makes no claims about customer adoption, production use or realized business results. All demo financial records are synthetic. For the implemented scope, see the [product case study](../../01-product-overview/case-study.md) and [Functional Design](../../02-requirements/functional-design.md).
