# MesseFlow — Decision Tables

**Status:** Reconstructed decision tables based on backend validation and analytics behavior; not recovered stakeholder policy. MF-BR identifiers are portfolio-local.

Legend: Y = yes; N = no; — = not relevant for that row. Reject means the requested operation does not complete successfully.

## DT-01 — Import row processing

| Catalogue identity resolved? | Required sheet/header and cell shape valid? | Business validation passes? | Identifier outcome | Excluded by user? | Result |
|---|---|---|---|---|---|
| N | — | — | — | N | Batch/row failure or INVALID; do not associate to another Exhibition. |
| Y | N | — | — | N | Workbook/batch failure or row INVALID with details. |
| Y | Y | N | — | N | INVALID with validation details. |
| Y | Y | Y | Identical duplicate | N | DUPLICATE; not confirmed as new data. |
| Y | Y | Y | Conflicting identifier/payload | N | CONFLICT; existing record not overwritten. |
| Y | Y | Y | No conflict | Y | EXCLUDED; not selected for confirmation. |
| Y | Y | Y | No conflict | N | VALID; can be selected for batch confirmation. |

Rules: MF-BR-003, MF-BR-015, MF-BR-016. Confirmation persists selected VALID rows only; imported Revenue/OPEX stays pending and plans Draft (MF-BR-006).

## DT-02 — Revenue confirmation

| Record exists? | Current state/type | Evidence valid? | Operation route | Outcome |
|---|---|---|---|---|
| N | — | — | Either | 404; no state change. |
| Y | PENDING_CONFIRMATION | Y | Standard confirm | Transition succeeds. |
| Y | PENDING_CONFIRMATION | N | Standard confirm | 400 validation; unchanged. |
| Y | Refund/Correction in PENDING_CLOSED_PERIOD_REVIEW | Y | Closed-period adjustment | Supported transition succeeds. |
| Y | Refund/Correction in PENDING_CLOSED_PERIOD_REVIEW | N | Closed-period adjustment | 400 validation; unchanged. |
| Y | Other type/state or already confirmed | Any | Ineligible route/repeat | 409 conflict; unchanged. |

Rules: MF-BR-005, MF-BR-007. Route-specific validation is service behavior; no authentication is applied.

## DT-03 — OPEX confirmation

| Expense exists? | Status supported for confirmation? | Evidence valid? | Allocation/period eligible for final total? | Outcome |
|---|---|---|---|---|
| N | — | — | — | 404; no state change. |
| Y | N | Any | Any | 409 conflict; no invalid transition. |
| Y | Y | N | Any | 400 validation; unchanged. |
| Y | Y | Y | Y | Confirmation succeeds; inclusion still follows eligible summary rules. |
| Y | Y | Y | N/unknown | Confirmation is separate; unresolved allocation/period can keep total excluded/incomplete. |

Rules: MF-BR-007, MF-BR-008, MF-BR-012.

## DT-04 — Financial Plan resolution

| Matching plan exists? | Matching Approved count | Selected ID supplied and eligible? | Actual Operating Profit complete? | Resolver/KPI outcome |
|---|---:|---|---|---|
| N | 0 | — | Any | No eligible plan; plan measures unavailable (e.g. NO_DATA or PERIOD_MISMATCH as returned). |
| Y | 1 | No selection needed | N | Unique plan resolves; achievement ACTUAL_INCOMPLETE. |
| Y | 1 | Yes, matches | Y | Use plan; achievement follows planned-profit sign rule. |
| Y | >1 | No | Any | AMBIGUOUS; do not silently select. |
| Y | >1 | Yes, candidate | Y | Use explicitly selected candidate. |
| Y | Any | Yes, not candidate | Any | Reject selection or leave ineligible according to API validation. |

Only exact same-exhibition and exact start/end-boundary Approved plans match. Draft does not qualify. Positive planned Operating Profit permits percentage; zero/negative means percentage null and absolute variance is used. Rules: MF-BR-013/014.

## DT-05 — Shared allocation proposal and decision

| Source exists/applicable? | Driver supported? | Destinations valid/unique? | Driver inputs complete and total positive? | Request/result |
|---|---|---|---|---|
| N | — | — | — | Reject/not found; no proposal. |
| Y | N | Any | Any | Reject validation; no confirmed allocation. |
| Y | Y | N | Any | Reject validation; no confirmed allocation. |
| Y | Y | Y | N (missing or zero total) | If accepted by service, create PENDING_ALLOCATION revision; allocated amounts may be null. |
| Y | Y | Y | Y | Backend calculates portions and creates PROPOSED revision. |

| Latest revision status | Source expense CONFIRMED_ELIGIBLE? | Decision | Outcome |
|---|---|---|---|
| PROPOSED | Y | Confirm | Confirm latest allocation revision. |
| PROPOSED | Any | Reject | Reject proposal where service permits. |
| PENDING_ALLOCATION | Any | Confirm | Conflict; remains unconfirmed. |
| PROPOSED | N | Confirm | Conflict; source prerequisite fails. |
| Newer pending/null supersedes older proposal | Any | Summary read | Use latest state; do not fall back to older amount. |

Rules: MF-BR-008–011. Portions are backend-produced, not recalculated by frontend.

## DT-06 — Analytics completeness and dependent KPIs

| Revenue completeness | OPEX completeness | Matching Approved plan resolution | Actual Operating Profit | Revenue/OPEX output | Operating Profit | Financial Plan Achievement |
|---|---|---|---|---|---|---|
| COMPLETE | COMPLETE | Unique or explicit | Determinable | Complete metric values | Revenue − OPEX | Percentage if planned profit > 0; otherwise absolute variance only. |
| COMPLETE | COMPLETE | None/mismatch | Determinable | Complete metric values | Revenue − OPEX | Unavailable; no eligible plan. |
| COMPLETE | COMPLETE | AMBIGUOUS | Determinable | Complete metric values | Revenue − OPEX | AMBIGUOUS; no silent selection. |
| INCOMPLETE | Any | Any | Not final | Preserve returned value/pending/completeness fields | Null, INCOMPLETE | ACTUAL_INCOMPLETE when plan resolved; else resolver result. |
| Any | INCOMPLETE | Any | Not final | Preserve returned value/pending/completeness fields | Null, INCOMPLETE | ACTUAL_INCOMPLETE when plan resolved; else resolver result. |
| INSUFFICIENT_DATA with no incompleteness | Not COMPLETE | Any | Not determinable | Null/status, not zero | Null, INSUFFICIENT_DATA unless an input is INCOMPLETE | Not calculated from incomplete/insufficient actual. |

Null pending amount means no numeric amount returned; it does not establish absence of pending records. Pending amounts do not enter confirmed totals. Rules: MF-BR-012, MF-BR-014, MF-BR-017.
