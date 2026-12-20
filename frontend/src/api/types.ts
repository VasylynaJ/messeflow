export interface Exhibition {
  id: number
  name: string
  code: string
  demoExhibition: boolean
  financialDataSynthetic: boolean
  status?: string | null
  startDate?: string | null
  endDate?: string | null
  venue?: string | null
  city?: string | null
}

export type DataCompleteness = 'COMPLETE' | 'INCOMPLETE' | 'INSUFFICIENT_DATA'

export interface KpiMetric {
  value: number | null
  pendingConfirmationValue: number | null
  pendingAllocationValue: number | null
  completeness: DataCompleteness
  message: string | null
}

export interface PlanCandidate {
  id: number
  planId: string
  status: string
}

export interface FinancialPlanAchievement {
  status: string
  percentage: number | null
  absoluteVariance: number | null
  actualOperatingProfit: number | null
  plannedOperatingProfit: number | null
  candidatePlans: PlanCandidate[]
  periodMismatchedPlans: PlanCandidate[]
  selectedPlanId: number | null
  message: string | null
}

export interface FinancialAnalytics {
  exhibitionId: number
  exhibitionCode: string
  exhibitionName: string
  financialDataSynthetic: boolean
  periodStart: string
  periodEnd: string
  periodDurationDays: number
  periodType: string
  revenue: KpiMetric
  operatingExpenses: KpiMetric
  operatingProfit: KpiMetric
  approvedPlan: FinancialPlanRecord | null
  financialPlanAchievement: FinancialPlanAchievement
  plannedVsActualRevenue: PlanActualMeasure
  plannedVsActualOperatingExpenses: PlanActualMeasure
  plannedVsActualOperatingProfit: PlanActualMeasure
  deviationAnalysis: DeviationAnalysis
  financiallyComparable: boolean
  warnings: string[]
}

export interface PlanActualMeasure {
  actual: number | null
  planned: number | null
  variance: number | null
  percentageDeviation: number | null
  status: string
  direction: string | null
  message: string | null
}

export interface DeviationAnalysis {
  revenue: PlanActualMeasure
  operatingExpenses: PlanActualMeasure
  operatingProfit: PlanActualMeasure
}

export interface ComparisonExclusion {
  exhibitionId: number
  exhibitionCode: string
  reason: string
}

export interface CombinedMetric {
  value: number | null
  complete: boolean
  status: string
  includedExhibitionIds: number[]
  excludedExhibitions: ComparisonExclusion[]
  completenessByExhibition: Record<number, DataCompleteness>
  message: string | null
}

export interface ExhibitionPeriodRequest {
  exhibitionId: number
  periodStart: string
  periodEnd: string
  periodType: string
}

export interface ExhibitionComparisonRequest {
  exhibitions: ExhibitionPeriodRequest[]
  selectedPlanIds?: Record<number, number>
}

export interface ExhibitionComparisonResponse {
  exhibitions: FinancialAnalytics[]
  combinedActualOperatingProfit: CombinedMetric
  combinedFinancialPlanAchievement: CombinedMetric
  combinedAbsoluteVariance: CombinedMetric
  financiallyComparable: boolean
  warnings: string[]
  allFinancialDataSynthetic: boolean
}

export type RevenueStatus = 'CONFIRMED_ELIGIBLE' | 'PENDING_CONFIRMATION' | 'PENDING_CLOSED_PERIOD_REVIEW' | string

export interface RevenueRecord {
  id: number
  exhibitionId: number
  exhibitionCode: string
  transactionId: string
  transactionType: string
  description: string
  category: string
  amount: number
  serviceStartDate: string
  serviceEndDate: string
  customer: string | null
  partner: string | null
  supplier: string | null
  originalTransactionId: string | null
  originalRevenueId: number | null
  correctionReason: string | null
  otherExplanation: string | null
  evidenceReferenceOrDescription: string | null
  status: RevenueStatus
  financialDataSynthetic: boolean
  createdAt: string
  confirmedAt: string | null
}

export interface RevenuePeriodSummary {
  exhibitionId: number
  periodStart: string
  periodEnd: string
  confirmedRevenue: number | null
  pendingRevenue: number | null
  incomplete: boolean
}

export type ExpenseStatus = 'CONFIRMED_ELIGIBLE' | 'PENDING_CONFIRMATION' | 'PENDING_ALLOCATION' | 'PENDING_CLOSED_PERIOD_REVIEW' | string

export interface OperatingExpenseRecord {
  id: number
  exhibitionId: number
  exhibitionCode: string
  transactionId: string
  transactionType: string
  description: string
  category: string
  amount: number
  serviceStartDate: string
  serviceEndDate: string
  customer: string | null
  partner: string | null
  supplier: string | null
  originalTransactionId: string | null
  originalExpenseId: number | null
  correctionReason: string | null
  otherExplanation: string | null
  evidenceReferenceOrDescription: string | null
  status: ExpenseStatus
  financialDataSynthetic: boolean
  createdAt: string
  confirmedAt: string | null
}

export interface ExpensePeriodSummary {
  exhibitionId: number
  periodStart: string
  periodEnd: string
  confirmedExpenses: number | null
  pendingConfirmationExpenses: number | null
  pendingAllocationExpenses: number | null
  incomplete: boolean
}

export type AllocationStatus = 'PROPOSED' | 'PENDING_ALLOCATION' | 'CONFIRMED' | 'REJECTED' | string
export type AllocationDriver = 'EXHIBITION_AREA' | 'ACTUAL_USAGE' | 'TIME' | 'PARTICIPANTS'

export interface ExpenseAllocationPortion {
  exhibitionId: number
  exhibitionCode: string
  driverValue: number | null
  allocatedAmount: number | null
}

export interface ExpenseAllocationRecord {
  id: number
  expenseId: number
  revision: number
  driver: AllocationDriver
  status: AllocationStatus
  createdAt: string
  confirmedAt: string | null
  portions: ExpenseAllocationPortion[]
}

export interface ExpensePeriodAllocationPortion {
  periodStart: string
  periodEnd: string
  actualUseValue: number | null
  allocatedAmount: number | null
}

export interface ExpensePeriodAllocationRecord {
  id: number
  expenseId: number
  revision: number
  calculationBasis: string
  status: AllocationStatus
  createdAt: string
  confirmedAt: string | null
  portions: ExpensePeriodAllocationPortion[]
}

export type FinancialPlanStatus = 'Draft' | 'Approved' | string

export interface FinancialPlanRecord {
  id: number
  exhibitionId: number
  exhibitionCode: string
  planId: string
  plannedRevenue: number
  plannedOperatingExpenses: number
  plannedOperatingProfit: number
  planPeriodStart: string
  planPeriodEnd: string
  status: FinancialPlanStatus
  financialDataSynthetic: boolean
  createdAt: string
  approvedAt: string | null
}

export interface FinancialPlanResolution {
  exhibitionId: number
  periodStart: string
  periodEnd: string
  resolution: string
  matchingApprovedPlans: FinancialPlanRecord[]
  periodMismatchedApprovedPlans: FinancialPlanRecord[]
  selectedPlan: FinancialPlanRecord | null
  financialPlanAchievementBlocked: boolean
  reason: string | null
}

export type ImportBatchStatus = 'PREVIEW_READY' | 'CONFIRMED' | 'CANCELLED' | 'FAILED'
export type ImportRowStatus = 'VALID' | 'INVALID' | 'DUPLICATE' | 'CONFLICT' | 'EXCLUDED'
export type ImportRowType = 'REVENUE' | 'OPERATING_EXPENSE' | 'FINANCIAL_PLAN'

export interface ImportBatch {
  id: number
  exhibitionId: number | null
  exhibitionCode: string
  filename: string
  status: ImportBatchStatus
  uploadedAt: string
  confirmedAt: string | null
  failureDetails: string | null
  warnings: string[]
  rowCounts: Record<string, number>
}

export interface ImportRow {
  id: number
  sourceRowNumber: number
  type: ImportRowType
  status: ImportRowStatus
  persistedRecordId: number | null
  fields: Record<string, unknown>
  errors: string[]
}
