# MesseFlow — KPI and Data Analysis

**Status:** Reconstructed description of backend calculations and response semantics, based on analytics/domain services, DTOs and the existing KPI Dictionary. Not a recovered approved KPI specification. All demo financial records and values are synthetic.

## Calculation context

Analytics are scoped by immutable Exhibition database ID and requested period. Supported period types: MONTH, QUARTER, FULL_EXHIBITION_PERIOD. Explicit boundaries are supplied together; end cannot precede start. Revenue/OPEX use service dates; plans use plan period boundaries. Only eligible confirmed data contributes to confirmed actuals. Missing/incomplete is not zero.

Data completeness distinguishes COMPLETE, INCOMPLETE and INSUFFICIENT_DATA. Pending values are separate nullable fields. A null pending amount means the API returned no numeric amount; it does not prove there is no pending record.

## KPI definitions

### Revenue

- **Formula:** Sum of eligible confirmed Revenue amounts attributed to the requested Exhibition/period.
- **Inputs:** amount, status, service dates, transaction type, original transaction reference and Exhibition ID.
- **Inclusion/exclusion:** Only CONFIRMED_ELIGIBLE contributes. Service interval must be contained by the requested period for final confirmed inclusion. Linked Refund/Correction uses original Revenue service dates as implemented.
- **Pending/incomplete:** Pending is separate; overlapping pending rows or confirmed period-spanning rows can make the summary incomplete. No proration is asserted.
- **No-data:** Confirmed value may be null; do not substitute €0.
- **Synthetic example:** Historical Scenario A Revenue was €73,250. This is not a claim about a current complete baseline.

### Operating Expenses (OPEX)

- **Formula:** Sum of eligible confirmed expense amounts and qualifying confirmed allocation portions attributed to exhibition/period.
- **Inputs:** amount/status/service dates, Exhibition, latest shared allocation revision/portions, and period-allocation data where applicable.
- **Inclusion/exclusion:** Pending confirmation and unresolved/unconfirmed required allocation do not enter confirmed eligible totals. Latest allocation revision controls current state; older revisions remain historical.
- **Pending/incomplete:** Pending confirmation and allocation are separate nullable amounts. Null does not prove no pending record exists. Incomplete period/required allocation makes OPEX incomplete.
- **Current synthetic example:** Scenario B Demo A March: confirmed €40,050; pending confirmation €1,200; pending allocation €800; incomplete true.

### Operating Profit

- **Formula:** Revenue − Operating Expenses.
- **Required inputs:** Revenue and OPEX both COMPLETE for the same exhibition and period.
- **Incomplete:** If either input is incomplete, Operating Profit is null and INCOMPLETE. If an input is insufficient without incompleteness, result is unavailable/INSUFFICIENT_DATA. Missing value is never treated as zero.
- **Scenario A historical synthetic:** €73,250 − €40,050 = €33,200.
- **Scenario B current synthetic:** OPEX is incomplete, so current Operating Profit is unavailable/incomplete, not €33,200.

### Financial Plan Achievement

- **Formula:** Actual Operating Profit ÷ Planned Operating Profit × 100, only with COMPLETE actual Operating Profit, a matching Approved plan uniquely resolved or explicitly selected, and positive planned Operating Profit.
- **Inputs:** complete actual profit, same-exhibition exact-period Approved plan, planned profit and resolver outcome.
- **Exclusions:** Draft/missing/mismatched plan is ineligible. Multiple matching Approved plans remain AMBIGUOUS until selection. Incomplete actual yields ACTUAL_INCOMPLETE. Planned profit zero/negative yields null percentage and absolute variance instead.
- **Scenario A historical synthetic:** €33,200 / €35,000 × 100 ≈ 94.86%.
- **Scenario B current synthetic:** actual profit is incomplete, so achievement is unavailable/ACTUAL_INCOMPLETE despite an approved plan.

### Planned vs Actual and deviation analysis

- **Returned measures:** Backend provides actual, planned, variance, percentageDeviation, status and direction for Revenue, OPEX and Operating Profit where eligible.
- **Variance formulas:** Revenue = actual − planned. OPEX = planned − actual (positive indicates favorable lower spend). Operating Profit = actual − planned.
- **Percentage deviation:** variance ÷ planned × 100 when planned is positive; otherwise percentage is null and backend indicates absolute-variance-only/unavailable as applicable.
- **Incomplete behavior:** Without matching plan, planned/deviation fields are unavailable. If actual is null/incomplete, variance and percentage are null and state reports actual incomplete. Frontend displays backend values and does not calculate these formulas.
- **Scenario A historical synthetic:** Operating Profit variance = €33,200 − €35,000 = −€1,800 (unfavorable); achievement ≈94.86%.

## Cross-exhibition comparison

Comparison returns per-exhibition analytics, determinable combined measures, completeness, warnings and exclusion reasons. Financial comparability depends on period type/boundaries, completeness comparability across Revenue/OPEX/Operating Profit, and compatible plan-achievement status. Partial Operating Profit subtotal includes only determinable entries and is marked partial/incomplete; unavailable exhibitions are listed rather than silently added as zero. Synthetic classification remains visible. EUR-only is the MVP basis; conversion is not implemented.

## Distinct synthetic demo snapshots

| Measure | Scenario A — historical before pending expenses | Scenario B — current pending workflow |
|---|---:|---|
| Revenue | €73,250 | May remain €73,250 and complete according to current API response |
| Confirmed OPEX | €40,050 | €40,050 |
| Pending confirmation OPEX | Not present in historical snapshot | €1,200 |
| Pending allocation | Not present in historical snapshot | €800 |
| OPEX completeness | Baseline complete | Incomplete |
| Operating Profit | €33,200 | Unavailable/incomplete |
| Planned Revenue | €80,000 | Plan remains present; actual-vs-plan result may be incomplete |
| Planned OPEX | €45,000 | Plan remains present |
| Planned Operating Profit | €35,000 | Plan remains present |
| Financial Plan Achievement | 94.86% | Unavailable/ACTUAL_INCOMPLETE |
| Operating Profit variance | −€1,800 | Not currently calculable from incomplete actual |

Scenario A is a historical pre-pending snapshot and must not be presented as current complete Analytics. Every financial figure and record in both scenarios is synthetic.

## Sources and evidence limits

Implementation sources are FinancialAnalyticsService, RevenueService, OperatingExpenseService, analytics DTOs and entity status mappings. Portfolio references are KPI Dictionary, PO Decision Register, Demo Guide and current-state notes. Original approved KPI wording is unavailable; this documents observed calculation behavior. Period-spanning business policy approval and production currency support remain unverified.
