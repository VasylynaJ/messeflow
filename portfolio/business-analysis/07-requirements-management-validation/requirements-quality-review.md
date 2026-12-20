# MesseFlow — Requirements Quality Review

**Assessment scope:** Quality of the reconstructed portfolio requirements and their relationship to the current prototype. This is a portfolio-case-study readiness assessment, not production certification, stakeholder sign-off or verification of a real Messe Berlin operating environment.

## Overall assessment

**Readiness: Suitable for a carefully labeled portfolio case study, with corrections and evidence gaps disclosed. Not ready to be represented as production-ready or as a validated Messe Berlin solution.**

The portfolio has a substantial, cross-referenced requirements set: 25 portfolio-local functional requirements, 16 non-functional requirements, 22 reconstructed business rules, ten use cases, 35 acceptance criteria, six BPMN process models and 43 proposed business-level scenarios. The traceability matrix contains one row for each of the 41 catalogue requirements. MF-FR-025 and Saved Reports trace items are newly reconstructed from observed frontend behavior, not PO-approved. Coverage quality varies: implemented workflows are relatively well connected; security, operations and several quality attributes remain open or only partially evidenced.

## Strengths

- Scope and implementation are generally distinguished from future opportunities; CRUD restrictions, workflow states and backend-owned calculations are described.
- Import batch confirmation is distinguished from financial record confirmation; Revenue/OPEX pending status and Financial Plan Draft status are preserved in the documented flow.
- Financial completeness semantics are explicit: null/incomplete values are not silently zeroed, Operating Profit depends on complete Revenue and OPEX, and achievement depends on complete actual profit and eligible plan resolution.
- Allocation history and latest-revision precedence are called out, including the case where a latest pending/null revision supersedes a prior numeric proposal.
- Historical synthetic Scenario A is separated from current synthetic pending Scenario B.
- The unauthenticated workflow API and assumed stakeholder roles are disclosed as limitations.

## Main quality gaps

1. **Source provenance:** Original approved BRD, BR-01–33, US-01–39 and exact FIN-01–15 wording/mappings are not recovered. Current identifiers are reconstructed portfolio-local labels.
2. **Process-analysis evidence boundary:** The Phase 2 directory and its four expected artifacts are present, but their AS-IS/TO-BE descriptions are reconstructed and cannot establish the real organizational process.
3. **Saved Reports approval/evidence and behavior:** A reconstructed requirement, story, use case, acceptance criteria and proposed tests are now linked. This does not constitute Product Owner approval or executed test evidence. Source inspection found that opening a report with unchanged single-analytics inputs (or only changed comparison selections) may clear the displayed result without refetching it.
4. **Security and governance:** There is no authentication or authorization, and assumed actor labels do not imply implemented permissions. The state-changing API is suitable only for local/demo conditions as documented.
5. **Incomplete API contract formalization:** The manual API reference is not a formal OpenAPI specification; error response structures can vary by source.
6. **Allocation workflow boundary:** Shared allocation proposal/decision is supported, while public period-allocation decision operations are not. Documentation must not imply otherwise.
7. **NFR evidence:** Performance, accessibility, transport security, availability, disaster recovery and privacy/retention lack approved targets or test evidence.
8. **Verification provenance:** Test source files exist, but no test execution was performed for this phase. Proposed scenarios must not be reported as passed.

## Scenario integrity and demo claims

All demo financial data is synthetic. Scenario A is a historical pre-pending snapshot: Revenue €73,250; confirmed OPEX €40,050; Operating Profit €33,200; plan profit €35,000; achievement 94.86%; profit variance −€1,800. Those are not current complete analytics results after pending records were introduced.

Current Scenario B has confirmed OPEX €40,050, pending confirmation €1,200, pending allocation €800, expense IDs 78 and 79, and latest allocation ID 28/revision 3 in PROPOSED state for Demo A. Its OPEX is incomplete; current Operating Profit and Financial Plan Achievement may therefore be unavailable/incomplete. A null pending summary amount means no numeric amount is available in that response, not necessarily that no pending record exists.

## Recommendations by priority

### Before portfolio presentation

- Keep reconstruction and synthetic-data notices visible in the overview and demo guide.
- Present Scenario A and Scenario B as different snapshots; use Scenario B when demonstrating the current pending workflow.
- Avoid claims of stakeholder interviews, approval, adoption, measured benefits, internal data, production deployment or production security.
- Explain that all `MF-*`, `UC-*`, `AC-*`, `SRC-*`, `TS-*` identifiers are portfolio-local reconstruction labels; none replace unrecovered original IDs.

### Before further requirements baseline work

- Preserve the Phase 2 process analyses as reconstructed artifacts and keep their assumptions and evidence gaps explicit; do not present them as recovered organizational evidence.
- Confirm whether Saved Reports is an accepted product requirement or remains a prototype convenience; no approval is inferred by this documentation update. Separately fix and verify the fresh-fetch behavior before claiming every open reloads single-exhibition analytics.
- Clarify whether period-allocation workflow is MVP scope or future scope before writing API requirements.
- Formalize error response, audit attribution, retention, access control, and deployment boundaries before external use.

### Before any production-oriented claim

- Add authentication/authorization and a reviewed role model.
- Replace schema auto-update with reviewed, versioned migrations and verify upgrade/rollback strategy.
- Define and execute security, privacy, accessibility, performance, backup/recovery and compatibility validation against an agreed deployment context.
- Maintain a versioned API contract and automated contract tests.

## Conclusion

MesseFlow can be presented as a reconstructed BA/PO portfolio case study paired with a working local software prototype, provided the evidence boundary and current demo state are stated plainly. The requirements are useful for demonstrating structured analysis and traceability, but they are not a validated organizational baseline. No production readiness conclusion is supported.
