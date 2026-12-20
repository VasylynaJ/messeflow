# MesseFlow — Product Owner Decision Register (Portfolio Reconstruction)

**Document status:** Reconstructed portfolio register; not the recovered approved PO Decision Register.
**Purpose:** Record decision directions that can be supported from the available project context and distinguish them from current implementation observations and unresolved source gaps.

## Source and status convention

The accessible workspace does not contain the original PO Decision Register or the text of individual FIN-01–FIN-15 entries. Some historical decision context is available in the project conversation, and implementation behavior is inspectable in source. Exact original wording, dates, owners and FIN-ID mappings cannot be recovered from those sources.

This document therefore:

- records explicit project directions as **Established project decision (conversation-level wording)**;
- marks code-derived behavior as **Observed implementation** rather than treating it as Product Owner approval;
- records unverified interpretation as **Assumption / confirmation needed**;
- does not assign or paraphrase any FIN-01–FIN-15 ID without its source text.

“Established project decision” here means the direction was explicitly stated in the accessible project context. It is not a claim that the original register entry, exact approval wording, decision date or decision owner has been recovered.

## Established project decisions

| Topic | Status | Decision direction available in project context | Implementation relationship / note |
|---|---|---|---|
| MVP exhibition scope | Established project decision | The catalogue supports exactly ITB Berlin, Demo Exhibition A and Demo Exhibition B. Existing ITB Berlin ID 1 is preserved. | Current catalogue initializer defines these three entries and protects the expected ITB identity. |
| Exhibition identity | Established project decision | Generated Exhibition database ID is the immutable internal key and future financial foreign key. Stable technical code is not editable through the public catalogue API. | Current entities relate financial records to Exhibition; workbook selection resolves its code to the database identity. |
| Exhibition event dates | Established project decision | Event dates are not required for the MVP catalogue; financial service dates and Financial Plan periods are separate concepts. | Catalogue dates can be absent; transactions/plans have their own date fields. |
| Catalogue writes and history | Established project decision | Public MVP API is catalogue-read-only. Do not delete existing catalogue data or identities. | Only catalogue GET routes are exposed. No public deletion route exists. |
| Synthetic data | Established project decision | Demo Exhibition A and B are demo exhibitions; synthetic financial data must be explicitly identifiable and inherited from Exhibition, not overridden during import. | Catalogue and financial DTOs carry classification. All demonstration financial records are synthetic, including records under the ITB catalogue entry. |
| Currency and comparison | Established project decision | The MVP comparison basis is EUR-only. | Amounts have no per-record currency/conversion field. No foreign-currency conversion is implemented. |
| Financial record entry | Established project decision | Revenue, OPEX and Financial Plans enter through controlled workbook import. Ordinary direct CRUD/DELETE is excluded. | Public write routes expose supported workflow transitions, not general record CRUD. |
| Transaction identity and counterparties | Established project decision | Imported Transaction ID remains immutable after import confirmation. Customer and Partner remain separate fields. | Transaction IDs are not in the correction allowlist; Customer and Partner are distinct fields. |
| Financial synthetic classification | Established project decision | Import cannot override the Exhibition's synthetic financial-data classification. | Financial entities inherit the flag from their Exhibition. |
| Revenue/OPEX confirmation | Established project direction | Import-batch confirmation and financial-record confirmation are separate. Pending Revenue/OPEX stays outside confirmed totals until its own confirmation workflow. Confirmation requires supporting evidence. | Revenue and OPEX expose separate evidence-backed confirmation endpoints and status eligibility checks; pending values are represented separately. |
| Plan approval and matching | Established project direction | Imported plans begin Draft; only Approved matching plans are eligible. Multiple matching plans require explicit selection. | Backend enforces Draft-to-Approved, exact Exhibition/period matching and ambiguous resolution without silent selection. |
| Authentication | Established project decision | Authentication and role management are deferred from this task/MVP scope. | Workflow endpoints are unauthenticated. Existing `WORKFLOW-API-SECURITY.md` limits them to local/demo use. |
| Deletion after financial references | Established project decision | Exhibition identity and history must be preserved; deletion must not be allowed once financial records reference an Exhibition. | Catalogue deletion is not exposed in the public MVP API. No general financial DELETE route is exposed. |

The conversation established these directions at project level; exact historical register language and FIN identifiers remain unavailable.

## Revenue and OPEX decision details: implementation observations

The following behaviors are visible in current code. They are useful for documenting the working MVP, but should not be represented as exact FIN decisions without recovering the register:

- Transaction types include Standard, Refund, Correction and Other.
- Standard/Other amounts must be positive; Refund/Correction amounts cannot be zero and may be negative. Refund/Correction references an existing transaction in the same Exhibition and requires a reason.
- Service End Date cannot precede Service Start Date. Period summaries require service coverage within the requested reporting period for confirmed inclusion; linked adjustments use the original record's service interval for attribution.
- Revenue has a separate closed-period adjustment confirmation route for eligible Refund/Correction records.
- OPEX confirmation and shared-allocation decisions are separate. Allocation proposals use explicit driver/portion data, domain reconciliation checks and retained revisions.
- The controller exposes reads for period-allocation history but no full public period-allocation proposal/decision workflow.

These are source observations, not a recovered approval record for policies on closed-period handling, allocation process or service intervals spanning reporting periods.

## Financial Plan decisions: implementation observations

- Plan ID is unique within an Exhibition; duplicate imported plans are not overwritten.
- Planned Revenue/OPEX are required, nonnegative and limited to two decimal places; planned Operating Profit is derived as Revenue minus OPEX.
- Approval is a Draft-only transition. Analytics considers matching Approved plans.
- Matching is exact on Exhibition and both period boundaries. Multiple matches remain ambiguous until selected.
- Financial Plan Achievement is an implementation formula recorded in the [KPI Dictionary](KPI-dictionary.md); formal approval of that exact formula cannot be traced to a recovered KPI Dictionary.

## Excel Import and FIN-01–FIN-15

### Exact FIN decision text available

**None of the individual FIN-01–FIN-15 decision statements or their mapping is recoverable from the accessible workspace.** The original PO Decision Register was not present, and no source file or retained excerpt containing FIN identifiers was found. Consequently, this register does not invent a FIN-ID-to-decision crosswalk.

### Established import directions and observed workbook rules

| Topic | Status | Recoverable direction or implementation behavior |
|---|---|---|
| Controlled import | Established project decision | Financial records are entered through the shared workbook import process; there is no ordinary direct financial CRUD. |
| Workbook type and structure | Observed implementation | Nonempty `.xlsx` with exactly `Exhibition`, `Revenue`, `Operating Expenses`, `Financial Plan` sheets. |
| Workbook Exhibition identification | Established project decision / observed implementation | Workbook Exhibition ID uses a supported catalogue code (for example DEMO-A); importer validates the exact catalogue name and resolves to Exhibition database ID. |
| Workbook headers | Observed implementation | Header sets are defined in `ImportService`: Exhibition ID/Name; transaction fields for Revenue/OPEX; Plan ID, planned amounts and plan period fields for Financial Plan. The importer requires all listed headers; some row values may be optional. |
| Date and amount cell validation | Observed implementation | Workbook dates must be native Excel dates; amounts must be numeric cells, use no more than two decimals and obey transaction/plan sign rules. Service and plan end dates cannot precede their starts. |
| Preview state | Observed implementation | Batch states include PREVIEW_READY, CONFIRMED, CANCELLED and FAILED; row states include VALID, INVALID, DUPLICATE, CONFLICT and EXCLUDED. |
| Correction | Established project direction / observed implementation | Only Invalid rows can be corrected; allowlisted fields are revalidated. Transaction ID, Exhibition identity, Plan ID and Original Transaction ID are not correction fields. Existing records are not overwritten. |
| Duplicate and conflict handling | Established project direction / observed implementation | Identical repeated data and identifier conflicts are distinguishable; existing financial data is not silently overwritten. |
| Exclusion | Observed implementation | Excluded rows do not participate in duplicate grouping and are not selectable for batch confirmation. |
| Batch confirmation | Established project decision | Batch confirmation creates selected valid records but does not confirm Revenue/OPEX. Imported Revenue/OPEX starts pending; imported Financial Plans start Draft. |
| Cancellation and history | Observed implementation | A preview-ready batch can be cancelled; closed batches cannot be edited or cancelled. Batch/row status and persisted record IDs are returned where available. |
| Synthetic data | Established project decision | Synthetic status is inherited from Exhibition and cannot be changed through import. |

The statements above preserve the distinction between project-level direction and current code behavior. They do not assign any of these topics to FIN-01 through FIN-15.

## Explicit MVP exclusions and known limitations

| Item | Status | Register note |
|---|---|---|
| Authentication and role management | Established exclusion; observed limitation | Deferred. Workflow endpoints are unauthenticated and unsuitable for untrusted/public exposure. |
| Exhibition catalogue administration | Established exclusion | No public create, edit or delete endpoints; the supported catalogue is fixed. |
| Direct financial CRUD and deletion | Established exclusion | Data enters through controlled import; the public API exposes reads and specific state transitions rather than ordinary CRUD. |
| Additional import layouts and template download | Out of scope / not implemented | Current mapping only; no template-generation endpoint is documented or exposed. |
| Period-allocation management | Known limitation | History is readable, but the complete proposal/confirmation/rejection API flow is not exposed. |
| Multi-currency conversion | Established EUR-only MVP boundary | No conversion or mixed-currency comparison is implemented. |
| Production schema migration framework | Known technical limitation | Local Hibernate `ddl-auto: update`; no versioned database migration framework is present in the workspace. |
| Production deployment and real organizational integration | Not delivered | No production deployment or Messe Berlin system/data integration is claimed. |

## Assumptions and questions requiring Product Owner/source confirmation

- Recover FIN-01–FIN-15 verbatim, including status, decision owner/date, rationale and affected requirements before assigning IDs.
- Recover the approved KPI Dictionary before marking any KPI formula as formally approved.
- Confirm whether the implementation's closed-period Refund/Correction path reflects an approved policy or a technical behavior that still requires approval.
- Confirm whether the current full-containment service-period rule and incomplete-data treatment match the approved business policy for cross-period Revenue/OPEX.
- Confirm whether the shared OPEX allocation drivers, effective scope and period-allocation limitations match the intended MVP decisions.
- Confirm whether EUR-only input/comparison is a strict business constraint or only a demo-data convention.
