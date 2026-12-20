# MesseFlow — KPI Dictionary (Portfolio Reconstruction)

**Document status:** Reconstructed from the current backend and available project context; not the recovered approved KPI Dictionary.
**Currency convention:** EUR-only MVP comparison, as established in project context.
**Data warning:** All financial data used for demonstrations is synthetic.

## Source and verification note

The accessible workspace contains no original KPI Dictionary or PO Decision Register. KPI definitions below describe the current implementation in `FinancialAnalyticsService`, `RevenueService`, `OperatingExpenseService` and their DTOs. They must not be presented as the exact wording of previously approved KPI definitions. Tests exist for principal formulas and edge cases; this documentation task did not rerun them.

The implementation stores monetary amounts as decimal values without a per-record currency field. The MVP treats them as EUR and does not convert or reconcile other currencies. Do not mix non-EUR inputs into comparison.

## Shared calculation context

- **Grain:** one Exhibition and one requested reporting period, unless a comparison request contains multiple Exhibition-period selections.
- **Identity:** financial records are scoped by the immutable Exhibition database ID. Workbook Exhibition ID uses the stable Exhibition catalogue code.
- **Dates:** service dates determine Revenue/OPEX period inclusion. Plan Period Start and End determine plan matching. Exhibition event dates are not required for this MVP.
- **Period types:** `MONTH`, `QUARTER` and `FULL_EXHIBITION_PERIOD`. Explicit date boundaries are required as a pair; the API rejects end-before-start. When both dates are omitted for a monthly analytics request, the controller defaults to the previous full calendar month in `Europe/Berlin`. The API accepts the listed period type but does not itself enforce that the supplied dates align to a calendar month or quarter.
- **Plan matching:** only Approved plans for the same Exhibition with exact equality on both requested period boundaries match. A selected plan must be among those candidates. Multiple matches remain ambiguous until explicitly selected.
- **Completeness:** API states are `COMPLETE`, `INCOMPLETE` and `INSUFFICIENT_DATA`. A null metric value is not a zero. Pending values are represented separately where applicable.
- **Rounding:** monetary inputs allow at most two decimal places. Analytics uses `BigDecimal` calculations (DECIMAL128 math context); percentage values are not capped at 100%.

## KPI definitions

### Revenue

- **Business meaning:** confirmed eligible Revenue attributable to one Exhibition and reporting period.
- **Formula:** `sum(amount)` for eligible confirmed Revenue whose effective service interval is fully contained in the requested period.
- **Data sources:** Revenue records and their Exhibition relationship; Revenue status, amount, service dates, transaction type and any referenced original Revenue.
- **Calculation rules:**
  - Only `CONFIRMED_ELIGIBLE` rows can contribute to the confirmed value.
  - A row must overlap the requested dates; for a confirmed total its effective start and end must both fall inside the period.
  - A Refund or Correction linked to an original uses the original Revenue's service dates for period attribution.
  - Overlapping pending rows remain visible in `pendingConfirmationValue` and do not enter the confirmed amount.
  - If there are no confirmed eligible rows, `value` is null, not zero.
- **Edge cases:** a pending or period-spanning record marks the period incomplete; a confirmed record that crosses a boundary is not prorated or split by the Revenue summary. An incomplete period does not become a complete Revenue figure merely because another confirmed amount exists.
- **MVP status:** Implemented. Automated tests cover confirmed/pending and period-boundary behavior; the full suite was not rerun for this documentation task.

### Operating Expenses (OPEX)

- **Business meaning:** confirmed eligible Operating Expense amount attributable to one Exhibition and reporting period, including only allocation portions that satisfy current status and period rules.
- **Formula:** sum of eligible confirmed expense amounts, or confirmed allocation portions, for the period.
- **Data sources:** Operating Expense records, status, amount, service dates, Exhibition relationship, latest shared allocation/period distribution and its portions and status.
- **Calculation rules:**
  - Only `CONFIRMED_ELIGIBLE` OPEX contributes.
  - Ordinary unallocated expense must have its service interval contained in the requested period.
  - For a shared expense, only the latest confirmed allocation and the portion belonging to the requested Exhibition can contribute; unresolved allocation is reported separately as pending allocation/incomplete.
  - Allocation revisions are retained, but the highest revision number is authoritative for the current summary. A newer `PENDING_ALLOCATION` revision supersedes an older `PROPOSED` revision for current calculation; older revisions remain historical and are not combined with the latest revision.
  - For a confirmed period distribution, only confirmed portions contained in the requested period contribute.
  - A Refund or Correction linked to an original uses the original OPEX service dates for effective period attribution.
  - Pending confirmation and pending allocation values are separate fields; neither enters the confirmed amount.
  - If no eligible confirmed amount exists, `confirmedExpenses` is null, not zero.
- **Edge cases:** missing or unconfirmed allocation, a service interval spanning the requested boundary, a pending financial status or incomplete period distribution prevents a complete total. A null pending-amount field means no numeric pending amount was returned by the summary; it does not necessarily prove that no pending allocation record exists. The public API exposes period-allocation history but not a full public period-allocation decision workflow.
- **MVP status:** Implemented. OPEX/analytics tests cover pending allocation exclusion, confirmation, period boundaries and allocation behavior; the full suite was not rerun for this documentation task.

### Operating Profit

- **Business meaning:** actual operating result for one Exhibition and reporting period.
- **Formula:** `Revenue − Operating Expenses`.
- **Data sources:** the Revenue and OPEX KPI metrics above.
- **Calculation rules:** calculated only if both Revenue and OPEX have `COMPLETE` completeness and non-null values.
- **Edge cases:** if either input is `INCOMPLETE`, Operating Profit is null and marked `INCOMPLETE`; if required data is absent or insufficient without a pending/incomplete signal, it is null and marked `INSUFFICIENT_DATA`. Missing values are never treated as zero.
- **MVP status:** Implemented. Automated tests cover complete inputs, pending/incomplete inputs, missing inputs and exhibition isolation; the full suite was not rerun for this documentation task.

### Financial Plan Achievement

- **Business meaning:** actual Operating Profit expressed against the single eligible Approved Financial Plan for the same Exhibition and exact reporting period.
- **Formula:**
  - If planned Operating Profit is positive: `actual Operating Profit ÷ planned Operating Profit × 100`.
  - If planned Operating Profit is zero or negative: return `actual Operating Profit − planned Operating Profit` as an absolute variance; do not calculate a percentage.
- **Data sources:** complete actual Operating Profit; Financial Plan planned Revenue and OPEX; plan's derived planned Operating Profit; plan status and exact period boundaries; optional explicitly selected plan ID.
- **Calculation rules:**
  - A plan begins Draft on import; only Approved plans are candidates.
  - Plan matching requires exact equality of both Plan Period Start/End with the requested period and the same Exhibition.
  - A unique candidate can be resolved. Multiple candidates produce `AMBIGUOUS` until one is explicitly selected.
  - No matching plan produces `NO_DATA` or `PERIOD_MISMATCH`; incomplete actual Operating Profit produces `ACTUAL_INCOMPLETE`.
  - Planned Operating Profit is calculated by the backend as planned Revenue minus planned OPEX.
- **Edge cases:** no plan, only period-mismatched plans, invalid selected plan, multiple matching plans, incomplete actual profit, or zero/negative planned profit. Achievement is not capped at 100%.
- **MVP status:** Implemented. Integration tests cover approved-plan calculation, ambiguous and exact-period resolution, plan mismatch, incomplete actual and zero/nonpositive planned profit; the full suite was not rerun for this documentation task.

### Planned vs Actual

- **Business meaning:** comparison of an actual metric against the selected matching Approved plan.
- **Data sources:** backend actual Revenue, OPEX and Operating Profit metrics plus planned Revenue/OPEX and derived planned Operating Profit from the selected plan.
- **Calculation rules and formulas:**

| Measure | Variance formula | Interpretation of positive variance | Percentage deviation |
|---|---|---|---|
| Revenue | `actual Revenue − planned Revenue` | Above plan; backend labels `FAVORABLE` | `variance ÷ planned Revenue × 100` when plan is positive |
| Operating Expenses | `planned OPEX − actual OPEX` | Below plan; backend labels `FAVORABLE` | `variance ÷ planned OPEX × 100` when plan is positive |
| Operating Profit | `actual Operating Profit − planned Operating Profit` | Above plan; backend labels `FAVORABLE` | `variance ÷ planned Operating Profit × 100` when plan is positive |

- **Edge cases:** with no resolved plan, the planned value and variance are unavailable; with incomplete actual, variance and percentage are unavailable. If the planned denominator is zero or negative, percentage is null and the response indicates absolute-variance-only status. Revenue, OPEX and Profit use intentionally different variance signs to reflect their direction of benefit in the implementation.
- **MVP status:** Implemented. Automated analytics tests assert planned-versus-actual variances; the full suite was not rerun for this documentation task.

### Absolute and percentage deviations

- **Business meaning:** the monetary gap and, where mathematically supported, the relative gap between actual and plan.
- **Absolute formula:** use the metric-specific variance formulas in Planned vs Actual above. For plan achievement fallback, use `actual Operating Profit − planned Operating Profit`.
- **Percentage formula:** `metric-specific variance ÷ planned value × 100`, only when the corresponding planned value is greater than zero.
- **Data sources:** actual and plan values in the analytics response.
- **Calculation rules:** the backend returns percentage deviation only when a positive denominator and complete actual exist. It does not substitute a denominator or compute a front-end estimate.
- **Edge cases:** zero/negative plan yields an absolute-only response; missing plan or incomplete actual yields unavailable variance; null is not displayed as 0%.
- **MVP status:** Implemented. Formula and nonpositive-plan cases are covered by analytics integration tests; the full suite was not rerun for this documentation task.

### Pending and confirmed amounts

- **Business meaning:** visibility into financial values not yet eligible for confirmed totals.
- **Formula:** confirmed and pending values are summed separately from domain rows/portions according to status and date overlap; a pending value is null when no pending rows are present.
- **Data sources:** Revenue/OPEX status and the corresponding domain period-summary DTOs.
- **Calculation rules:** `CONFIRMED_ELIGIBLE` is the state used for confirmed totals. Revenue pending confirmation is separate. OPEX exposes pending confirmation and pending allocation separately. Pending values never flow into confirmed Revenue/OPEX or Operating Profit.
- **Edge cases:** a confirmed record that overlaps but is not fully within the requested period can make the metric incomplete without becoming pending. A null pending field means the API returned no numeric amount; it is not conclusive evidence that no pending allocation record exists. No rows is represented as unavailable/insufficient, not a confirmed zero.
- **MVP status:** Implemented. Tests verify pending visibility and exclusion from confirmed values; the full suite was not rerun for this documentation task.

### Incomplete financial data

- **Business meaning:** a signal that the available values cannot safely be treated as a final period result.
- **Formula:** no monetary formula. Domain summaries mark a period incomplete when overlapping rows are pending, span the requested boundary, or have unresolved allocation conditions; analytics maps that flag to `INCOMPLETE`. With no confirmed value and no incomplete condition, completeness is `INSUFFICIENT_DATA`.
- **Data sources:** Revenue and OPEX summary flags, pending measures, allocation status, and resulting KPI completeness.
- **Calculation rules:** an incomplete Revenue or OPEX prevents final Operating Profit. An incomplete Operating Profit prevents Financial Plan Achievement. Warnings/messages explain data gaps.
- **Edge cases:** a numeric partial subtotal can exist in a comparison response, but its `complete` flag and exclusions indicate it is not a full combined result.
- **MVP status:** Implemented. Integration tests cover pending, absent data and incomplete Operating Profit; the full suite was not rerun for this documentation task.

### Multi-exhibition comparison

- **Business meaning:** compare per-Exhibition metrics for supplied reporting periods and return combined Operating Profit and plan measures where eligible.
- **Data sources:** per-Exhibition analytics responses, completeness, period type/dates, synthetic flags and Approved plan resolution.
- **Calculation rules:**
  - Combined actual Operating Profit is the sum of determinable per-Exhibition Operating Profit values. If some values are unavailable, the response can contain a partial subtotal with excluded Exhibitions and `complete=false`; unavailable values are not silently added as zero. If none is determinable, status is `NO_DATA`.
  - Combined plan achievement is weighted: `sum(actual Operating Profit for included Exhibitions) ÷ sum(planned Operating Profit for included Exhibitions) × 100`. An included Exhibition needs complete actual profit and a matching selected/unique Approved plan with positive planned profit.
  - If any comparison entry has ambiguous plan resolution, combined plan achievement is withheld as `AMBIGUOUS` until plan selections resolve that ambiguity.
  - Combined absolute variance is `sum(actual Operating Profit) − sum(planned Operating Profit)` for eligible entries with complete actual profit and positive planned profit.
  - `financiallyComparable` requires matching period types, identical period boundaries, complete and matching Revenue/OPEX/Profit completeness across Exhibitions, and matching plan-achievement status. Warnings and per-Exhibition exclusions are returned.
- **Edge cases:** mixed periods, differing coverage, no suitable plan, nonpositive planned profit, incomplete actual profit and ambiguous plan selection. `allFinancialDataSynthetic` is true only when every selected Exhibition is marked synthetic.
- **MVP status:** Implemented. Integration tests cover combined values, warnings, completeness and synthetic classification; the full suite was not rerun for this documentation task.

## Verified demo-state note

Two distinct synthetic Demo A March 2027 states must be kept separate. The **historical baseline before pending expenses** had Revenue €73,250, confirmed OPEX €40,050, Operating Profit €33,200, planned Revenue €80,000, planned OPEX €45,000, planned Operating Profit €35,000, Financial Plan Achievement 94.86%, and Operating Profit variance −€1,800. These baseline Operating Profit and achievement values are not current results.

The **current verified state** has confirmed OPEX €40,050, pending confirmation €1,200 and pending allocation €800. Expenses 78 and 79 are pending confirmation. Expense 79's latest allocation is ID 28, revision 3, `PROPOSED`, allocating €800 to Demo A, still unconfirmed. The March OPEX summary has `incomplete: true`; current Analytics marks OPEX incomplete, Operating Profit unavailable/incomplete, and Financial Plan Achievement `ACTUAL_INCOMPLETE`. The approved March plan remains present, but its existence does not make achievement calculable when actual Operating Profit is incomplete. All values and records are synthetic.

The Analytics frontend displays backend-fed metrics and charts; financial calculations remain in the backend. A null pending amount means no numeric amount is available from that response and must not be interpreted as proof that no pending allocation record exists.

## Source references in implementation

- `src/main/java/com/messeflow/messeflowapi/analytics/service/FinancialAnalyticsService.java`
- `src/main/java/com/messeflow/messeflowapi/financialplan/service/FinancialPlanService.java`
- `src/main/java/com/messeflow/messeflowapi/revenue/service/RevenueService.java`
- `src/main/java/com/messeflow/messeflowapi/expense/service/OperatingExpenseService.java`
- `src/test/java/com/messeflow/messeflowapi/analytics/FinancialAnalyticsIntegrationTest.java`
