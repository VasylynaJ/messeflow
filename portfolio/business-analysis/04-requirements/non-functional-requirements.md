# MesseFlow — Non-Functional Requirements and Characteristics

**Status:** Reconstructed artifact, not recovered or approved NFR baseline. MF-NFR identifiers are portfolio-local. “Observed” is source/configuration evidence, not independent performance or security certification.

| ID | Quality area | Requirement or characteristic | Status / evidence |
|---|---|---|---|
| MF-NFR-001 | Security | Before public/untrusted deployment, establish approved authentication and authorization; do not imply workflow APIs are protected. | **Observed:** no auth/role enforcement. **Proposed:** access control before exposure beyond local/demo. Role policy unresolved. |
| MF-NFR-002 | Security/configuration | Keep DB password outside tracked config and require runtime environment input without password fallback. | **Observed:** application.yaml references SPRING_DATASOURCE_PASSWORD. Secret-manager use/runtime handling not established. |
| MF-NFR-003 | Security/transport | Define transport protection for the chosen deployment. | **Unverified/proposed:** local Vite proxy/PostgreSQL do not establish production TLS or network security. |
| MF-NFR-004 | Performance | Evaluate analytics, import and reads against defined workload before production. | **Unverified:** no response-time, throughput, dataset or concurrency target recovered or measured. |
| MF-NFR-005 | Reliability | Surface service failures and do not render missing/stale metrics as zero. | **Observed:** loading/error/unavailable and completeness handling. Uptime, recovery and monitoring are unverified. |
| MF-NFR-006 | Data integrity | Preserve immutable exhibition relationships and implemented transaction/plan/import identity constraints. | **Observed:** JPA relations, validation/constraints and controlled import; not production integrity certification. |
| MF-NFR-007 | Data integrity | Keep pending, confirmed, rejected, Draft, Approved and incomplete states distinct. | **Observed:** domain transitions and analytics completeness; batch confirmation is separate from financial confirmation. |
| MF-NFR-008 | Data integrity/auditability | Retain allocation revisions; latest revision controls current summary while previous revisions remain historical. | **Observed:** revision entities/service behavior. Not a complete immutable audit ledger. |
| MF-NFR-009 | Usability | Make selected exhibition/period, pending values, completeness, warnings and unavailable results identifiable. | **Observed:** current UI displays these states. Formal representative-user testing is unverified. |
| MF-NFR-010 | Accessibility | Select and verify a keyboard/accessibility conformance target. | **Proposed/unverified:** no accessibility audit or standard conformance claim found. |
| MF-NFR-011 | Maintainability | Keep typed frontend API access and separate controller orchestration from domain services. | **Observed:** Axios/types and Spring controller/service structure. Long-term maintainability not measured. |
| MF-NFR-012 | Compatibility | Declare React/TypeScript/Vite, Java 17/Spring Boot, PostgreSQL and current .xlsx mapping as supported prototype stack. | **Observed:** project config. Browser/OS matrix and other workbook layouts unverified/not promised. |
| MF-NFR-013 | Auditability | Retain confirmation evidence and transition timestamps where implemented. | **Observed in part:** data fields exist. No authenticated actor attribution or full user audit trail. |
| MF-NFR-014 | Change management | Use reviewed versioned DB migrations and controlled deployment configuration before production. | **Proposed/not implemented:** local Hibernate ddl-auto update; no migration framework found. |
| MF-NFR-015 | API documentation | Maintain machine-readable API contract and verify against runtime before external integration. | **Proposed/not implemented:** portfolio API reference exists; no formal OpenAPI spec found. |
| MF-NFR-016 | Privacy/data handling | Define privacy and retention controls before introducing real customer/financial data. | **Observed:** demo financial data disclosed as synthetic. Policies and real-data readiness unverified. |

## Limitations and evidence gaps

This is a local/demo MVP. Available evidence does not establish production hosting, disaster recovery, backup restore tests, monitoring, penetration testing, accessibility conformance, load testing, privacy review or service-level commitments. No numeric quality target is introduced here. These require deployment context, threat model, data classification and stakeholder decisions.

All demo financial records are synthetic. Scenario A is a historical pre-pending baseline; Scenario B is current, with incomplete OPEX and unavailable/incomplete current Operating Profit and Financial Plan Achievement. Refer to portfolio README, KPI Dictionary, Demo Guide and BPMN catalog.
