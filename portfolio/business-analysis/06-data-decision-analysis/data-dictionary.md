# MesseFlow — Data Dictionary

**Status:** Reconstructed reference based on ten JPA entities, response DTOs and the existing ERD. It is not a live PostgreSQL catalog export or an approved Messe Berlin data specification. Types describe JPA mappings; no live schema query was performed.

## Conventions

Java types are paired with mapped SQL-oriented types. Numeric columns do not declare explicit precision/scale in these entity mappings; importer/domain rules impose amount validation including at most two decimals where specified. FK means owning relationship column; ID means generated primary key. Length/nullability reflect explicit annotations where supplied. Examples are synthetic illustrations. OneToMany collections are not columns. DTO/calculated fields are separated below.

## Persisted entities and mapped attributes

### Exhibition — exhibitions (10 columns)

| Attribute / column | Type | Meaning, constraints and synthetic example |
|---|---|---|
| id | Long / bigint ID | Generated internal identity and financial FK target. |
| name | String / varchar(150) | Required display name; e.g. Demo Exhibition A. |
| code | String / varchar(50) | Required unique immutable code; e.g. DEMO-A. |
| startDate / start_date | LocalDate / date | Optional retained event date; not required for MVP financial periods. |
| endDate / end_date | LocalDate / date | Optional retained event date; distinct from service/plan periods. |
| venue | String / varchar(150) | Optional venue; do not invent if absent. |
| city | String / varchar(100) | Optional city. |
| status | String / varchar(30) | Optional retained field; no catalogue lifecycle defined. |
| demoExhibition / demo_exhibition | Boolean / boolean | Optional demo-exhibition marker. |
| financialDataSynthetic / financial_data_synthetic | Boolean / boolean | Classification inherited by linked financial records. |

### Revenue — revenues (22 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated record identity. |
| exhibition / exhibition_id | Exhibition FK / bigint | Required immutable owning exhibition. |
| transactionId / transaction_id | String / text | Required immutable source ID; synthetic example SYN-REV-001. |
| transactionIdKey / transaction_id_key | String / text | Required normalized uniqueness key; unique with exhibition_id. |
| transactionType / transaction_type | Enum / varchar(20) | Required Standard, Refund, Correction or Other. |
| description | String / varchar(500) | Required description. |
| category | RevenueCategory / varchar(40) | Required: Exhibition Space Rental, Ticket Sales, Sponsorship, Advertising, Additional Services, Other Exhibition Revenue. |
| amount | BigDecimal / numeric | Required monetary amount. Import: max 2 decimals; Standard/Other positive; Refund/Correction nonzero and may be negative. |
| serviceStartDate / service_start_date | LocalDate / date | Required service start; e.g. 2027-03-01. |
| serviceEndDate / service_end_date | LocalDate / date | Required end; cannot precede start. |
| customer | String / varchar(150) | Optional customer dimension. |
| partner | String / varchar(150) | Optional separate partner dimension. |
| supplier | String / varchar(150) | Optional supplier dimension. |
| originalTransactionId / original_transaction_id | String / text | Optional source reference for adjustment. |
| originalRevenue / original_revenue_id | Revenue self-FK / bigint | Optional link to original Revenue. |
| correctionReason / correction_reason | String / text | Optional generally; required for Refund/Correction validation. |
| otherExplanation / other_explanation | String / varchar(250) | Optional explanation for Other where applicable. |
| evidenceReferenceOrDescription / evidence_reference_or_description | String / text | Confirmation evidence; nullable before confirmation. |
| status | RevenueStatus / varchar(40) | Required: CONFIRMED_ELIGIBLE, PENDING_CONFIRMATION, PENDING_CLOSED_PERIOD_REVIEW. |
| financialDataSynthetic / financial_data_synthetic | boolean | Required immutable classification inherited from Exhibition. |
| createdAt / created_at | Instant / timestamp mapping | Required immutable creation time. |
| confirmedAt / confirmed_at | Instant / timestamp mapping | Nullable confirmation time. |

### Operating Expense — operating_expenses (22 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated expense identity. |
| exhibition / exhibition_id | Exhibition FK / bigint | Required immutable owning exhibition. |
| transactionId / transaction_id | String / text | Required immutable transaction ID. |
| transactionIdKey / transaction_id_key | String / text | Required normalized key; unique with exhibition_id. |
| transactionType / transaction_type | Enum / varchar(20) | Required Standard, Refund, Correction or Other. |
| description | String / varchar(500) | Required description. |
| category | String / varchar(100) | Required approved OPEX category: Venue & Facilities, Equipment & Infrastructure, Marketing & Advertising, Personnel & Services, Logistics & Transportation, IT & Technical Services, Security & Safety, Cleaning & Waste Management, Other Exhibition Expenses. |
| amount | BigDecimal / numeric | Required monetary amount; importer validates precision and transaction-type sign rules. |
| serviceStartDate / service_start_date | LocalDate / date | Required service start. |
| serviceEndDate / service_end_date | LocalDate / date | Required service end; cannot precede start. |
| customer | String / varchar(150) | Optional customer. |
| partner | String / varchar(150) | Optional partner. |
| supplier | String / varchar(150) | Optional supplier. |
| originalTransactionId / original_transaction_id | String / text | Optional source reference for adjustment. |
| originalExpense / original_expense_id | OperatingExpense self-FK / bigint | Optional original-expense link. |
| correctionReason / correction_reason | String / text | Optional generally; adjustment validation may require it. |
| otherExplanation / other_explanation | String / varchar(250) | Optional explanation. |
| evidenceReferenceOrDescription / evidence_reference_or_description | String / text | Confirmation evidence; nullable before confirmation. |
| status | ExpenseStatus / varchar(40) | Required: CONFIRMED_ELIGIBLE, PENDING_CONFIRMATION, PENDING_ALLOCATION, PENDING_CLOSED_PERIOD_REVIEW. |
| financialDataSynthetic / financial_data_synthetic | boolean | Required immutable inherited synthetic flag. |
| createdAt / created_at | Instant / timestamp mapping | Required immutable creation time. |
| confirmedAt / confirmed_at | Instant / timestamp mapping | Nullable confirmation time. |

### Financial Plan — financial_plans (12 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated internal plan identity. |
| exhibition / exhibition_id | Exhibition FK / bigint | Required immutable Exhibition link. |
| planId / plan_id | String / varchar(50) | Required immutable workbook key; unique with exhibition_id. |
| plannedRevenue / planned_revenue | BigDecimal / numeric | Required planned Revenue; importer rejects negative and >2 decimal input. |
| plannedOperatingExpenses / planned_operating_expenses | BigDecimal / numeric | Required planned OPEX; same importer constraints. |
| plannedOperatingProfit / planned_operating_profit | BigDecimal / numeric | Required stored value, derived at plan creation as planned Revenue minus planned OPEX. |
| planPeriodStart / plan_period_start | LocalDate / date | Required immutable plan start; independent of event dates. |
| planPeriodEnd / plan_period_end | LocalDate / date | Required immutable plan end; must not precede start. |
| status | FinancialPlanStatus / varchar(16) | Required DRAFT or APPROVED. Import creates Draft; only Draft can be approved. |
| financialDataSynthetic / financial_data_synthetic | boolean | Required immutable inherited flag. |
| createdAt / created_at | Instant / timestamp mapping | Required immutable creation time. |
| approvedAt / approved_at | Instant / timestamp mapping | Nullable approval timestamp. |

### ImportBatch — import_batch (10 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated batch identity. |
| exhibition / exhibition_id | Exhibition FK / bigint | Nullable optional resolved Exhibition link. |
| exhibitionCode / exhibition_code | String / varchar(100) | Required workbook code snapshot. |
| filename | String / text | Required uploaded filename, not workbook contents. |
| submittedBy | String / text | Optional submitter label; not authenticated identity. |
| uploadedAt / uploaded_at | Instant / timestamp mapping | Required upload time. |
| confirmedAt / confirmed_at | Instant / timestamp mapping | Nullable batch confirmation time. |
| status | ImportBatchStatus / varchar(30) | Required PREVIEW_READY, CONFIRMED, CANCELLED or FAILED. |
| failureDetails / failure_details | String / varchar(2000) | Optional failure detail. |
| warningDetails / warning_details | String / text | Optional warnings. |

### ImportRow — import_row (8 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated preview row identity. |
| batch / batch_id | ImportBatch FK / bigint | Required parent batch. |
| type | ImportRowType / varchar(30) | Required REVENUE, OPERATING_EXPENSE or FINANCIAL_PLAN. |
| status | ImportRowStatus / varchar(30) | Required VALID, INVALID, DUPLICATE, CONFLICT or EXCLUDED. |
| sourceRowNumber / source_row_number | int / integer | Required source sheet row locator. |
| payload | String / text | Required serialized row content for preview workflow. |
| errors | String / text | Required serialized validation information; empty representation can mean no row issue. |
| persistedRecordId / persisted_record_id | Long / bigint | Nullable polymorphic created-record ID; deliberately not an FK. |

### ExpenseAllocation — expense_allocations (7 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated allocation revision ID. |
| operatingExpense / operating_expense_id | OperatingExpense FK / bigint | Required immutable source expense. |
| revisionNumber / revision_number | int / integer | Required immutable revision, unique per expense. |
| driver | AllocationDriver / varchar(30) | Required immutable EXHIBITION_AREA, ACTUAL_USAGE, TIME or PARTICIPANTS. |
| status | AllocationStatus / varchar(30) | Required PROPOSED, PENDING_ALLOCATION, CONFIRMED or REJECTED. |
| createdAt / created_at | Instant / timestamp mapping | Required immutable revision creation time. |
| confirmedAt / confirmed_at | Instant / timestamp mapping | Nullable confirmation timestamp. |

### ExpenseAllocationPortion — expense_allocation_portions (5 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated portion identity. |
| allocation / allocation_id | ExpenseAllocation FK / bigint | Required immutable revision parent. |
| exhibition / exhibition_id | Exhibition FK / bigint | Required destination Exhibition; unique within revision. |
| driverValue / driver_value | BigDecimal / numeric | Nullable driver input for destination; domain validation applies. |
| allocatedAmount / allocated_amount | BigDecimal / numeric | Nullable calculated amount; may be null while allocation is pending. |

### ExpensePeriodDistribution — expense_period_distributions (7 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated period-distribution revision ID. |
| expense / operating_expense_id | OperatingExpense FK / bigint | Required immutable source expense. |
| revisionNumber / revision_number | int / integer | Required immutable revision, unique per expense. |
| calculationBasis / calculation_basis | String / text | Required immutable basis description. |
| status | AllocationStatus / varchar(30) | Required status enum used by mapping. |
| createdAt / created_at | Instant / timestamp mapping | Required creation time. |
| confirmedAt / confirmed_at | Instant / timestamp mapping | Nullable confirmation time. |

### ExpensePeriodPortion — expense_period_portions (6 columns)

| Attribute / column | Type | Meaning, constraints and example |
|---|---|---|
| id | Long / bigint ID | Generated period-portion identity. |
| distribution / distribution_id | ExpensePeriodDistribution FK / bigint | Required immutable distribution parent. |
| periodStart / period_start | LocalDate / date | Required immutable portion start. |
| periodEnd / period_end | LocalDate / date | Required immutable portion end. |
| actualUseValue / actual_use_value | BigDecimal / numeric | Nullable stored usage input. |
| allocatedAmount / allocated_amount | BigDecimal / numeric | Nullable stored amount for period. |

**Attribute count:** 111 declared entity fields across ten entities: 109 persisted mapped columns (including owning FK fields) plus two inverse OneToMany collections, ExpenseAllocation.portions and ExpensePeriodDistribution.portions. The collections are relationships, not columns. Derived DTO fields are excluded.

## Business-level and response-only concepts (not extra database columns)

| Concept / API field | Type | Meaning |
|---|---|---|
| KPI value | nullable BigDecimal | Confirmed metric when complete; null is not numeric zero. |
| pendingConfirmationValue | nullable BigDecimal | Numeric pending confirmation amount if available; null means no number returned. |
| pendingAllocationValue | nullable BigDecimal | Numeric pending allocation if available; null does not prove no pending allocation record exists. |
| completeness | enum | COMPLETE, INCOMPLETE or INSUFFICIENT_DATA for a KPI. |
| financialPlanAchievement | structured DTO | Status, percentage or absolute variance, actual/planned profit, candidates and selected plan ID; not persisted KPI column. |
| planned-vs-actual/deviation | structured DTO | Actual, planned, variance, percentage deviation, status and direction returned by analytics. |
| financiallyComparable | boolean | Backend comparison signal, not a stored financial flag. |
| warnings/exclusions | list/string or DTOs | Explanation of non-comparable or excluded comparison results. |
| Counterparty fields | Customer/Partner/Supplier strings | Separate stored fields; no unified counterparty entity is mapped. |
| Import preview validation | row status and serialized errors | Import workflow view; not a typed financial-domain entity. |

## Relationships and evidence limits

The existing ERD contains ten entities: exhibitions, revenues, operating_expenses, financial_plans, import_batch, import_row, expense_allocations, expense_allocation_portions, expense_period_distributions and expense_period_portions. Revenue/OPEX/plans require Exhibition; Revenue/OPEX may self-reference originals; batch optionally links Exhibition and rows require batch; allocations/distributions require an expense; allocation portions require allocation and destination Exhibition; period portions require a distribution. persisted_record_id is not an FK. No direct Revenue-to-plan or ImportRow-to-financial-record FK is mapped.

Sources: ten backend entity classes, module response DTOs and portfolio/03-domain-and-data/ERD.mmd. This phase did not query the live database catalog; physical types should be confirmed from a schema export before claiming a live schema dictionary.
