import axios, { AxiosError } from 'axios'
import type {
  AllocationDriver,
  ExpenseAllocationRecord,
  ExpensePeriodAllocationRecord,
  ExpensePeriodSummary,
  Exhibition,
  FinancialAnalytics,
  FinancialPlanRecord,
  FinancialPlanResolution,
  ExhibitionComparisonRequest,
  ExhibitionComparisonResponse,
  ImportBatch,
  ImportRow,
  OperatingExpenseRecord,
  RevenuePeriodSummary,
  RevenueRecord,
} from './types'

export interface ApiErrorPayload {
  status?: number
  error?: string
  message?: string
  fieldErrors?: Record<string, string>
}

export class ApiClientError extends Error {
  readonly status?: number
  readonly fieldErrors: Record<string, string>

  constructor(message: string, status?: number, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiClientError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  headers: { Accept: 'application/json' },
})

api.interceptors.response.use(
  (response) => response,
  (reason: unknown) => {
    if (axios.isAxiosError<ApiErrorPayload>(reason)) {
      const error = reason as AxiosError<ApiErrorPayload>
      const payload = error.response?.data
      const message = payload?.message ?? (error.response
        ? `The server returned ${error.response.status}.`
        : 'The API could not be reached. Check that the backend is running.')
      return Promise.reject(new ApiClientError(message, error.response?.status, payload?.fieldErrors ?? {}))
    }
    return Promise.reject(new ApiClientError('An unexpected error occurred.'))
  },
)

export async function fetchExhibitions(signal?: AbortSignal): Promise<Exhibition[]> {
  const response = await api.get<Exhibition[]>('/exhibitions', { signal })
  return response.data
}

export async function fetchAnalytics(
  exhibitionId: number,
  selectedPlanId?: number,
  signal?: AbortSignal,
  period?: { periodStart: string; periodEnd: string; periodType: string },
): Promise<FinancialAnalytics> {
  const response = await api.get<FinancialAnalytics>(`/exhibitions/${exhibitionId}/analytics`, {
    params: {
      ...(period ? { periodStart: period.periodStart, periodEnd: period.periodEnd, periodType: period.periodType } : {}),
      ...(selectedPlanId === undefined ? {} : { selectedPlanId }),
    },
    signal,
  })
  return response.data
}

export async function compareExhibitions(request: ExhibitionComparisonRequest, signal?: AbortSignal): Promise<ExhibitionComparisonResponse> {
  const response = await api.post<ExhibitionComparisonResponse>('/analytics/exhibitions/comparison', request, { signal })
  return response.data
}

export async function fetchRevenue(exhibitionId: number, signal?: AbortSignal): Promise<RevenueRecord[]> {
  const response = await api.get<RevenueRecord[]>(`/exhibitions/${exhibitionId}/revenue`, { signal })
  return response.data
}

export async function fetchRevenueById(revenueId: number, signal?: AbortSignal): Promise<RevenueRecord> {
  const response = await api.get<RevenueRecord>(`/revenue/${revenueId}`, { signal })
  return response.data
}

export async function fetchRevenueSummary(
  exhibitionId: number,
  periodStart: string,
  periodEnd: string,
  signal?: AbortSignal,
): Promise<RevenuePeriodSummary> {
  const response = await api.get<RevenuePeriodSummary>(`/exhibitions/${exhibitionId}/revenue/summary`, {
    params: { periodStart, periodEnd },
    signal,
  })
  return response.data
}

export async function confirmRevenue(
  revenueId: number,
  evidenceReferenceOrDescription: string,
  closedPeriodAdjustment = false,
): Promise<RevenueRecord> {
  const path = closedPeriodAdjustment
    ? `/revenue/${revenueId}/confirm-closed-period-adjustment`
    : `/revenue/${revenueId}/confirm`
  const response = await api.post<RevenueRecord>(path, { evidenceReferenceOrDescription })
  return response.data
}

export async function fetchOperatingExpenses(exhibitionId: number, signal?: AbortSignal): Promise<OperatingExpenseRecord[]> {
  const response = await api.get<OperatingExpenseRecord[]>(`/exhibitions/${exhibitionId}/expenses`, { signal })
  return response.data
}

export async function fetchOperatingExpenseById(expenseId: number, signal?: AbortSignal): Promise<OperatingExpenseRecord> {
  const response = await api.get<OperatingExpenseRecord>(`/expenses/${expenseId}`, { signal })
  return response.data
}

export async function fetchExpenseSummary(
  exhibitionId: number,
  periodStart: string,
  periodEnd: string,
  signal?: AbortSignal,
): Promise<ExpensePeriodSummary> {
  const response = await api.get<ExpensePeriodSummary>(`/exhibitions/${exhibitionId}/expenses/summary`, {
    params: { periodStart, periodEnd },
    signal,
  })
  return response.data
}

export async function confirmOperatingExpense(
  expenseId: number,
  evidenceReferenceOrDescription: string,
): Promise<OperatingExpenseRecord> {
  const response = await api.post<OperatingExpenseRecord>(`/expenses/${expenseId}/confirm`, { evidenceReferenceOrDescription })
  return response.data
}

export async function fetchExpenseAllocations(expenseId: number, signal?: AbortSignal): Promise<ExpenseAllocationRecord[]> {
  const response = await api.get<ExpenseAllocationRecord[]>(`/expenses/${expenseId}/allocations`, { signal })
  return response.data
}

export async function fetchExpensePeriodAllocations(expenseId: number, signal?: AbortSignal): Promise<ExpensePeriodAllocationRecord[]> {
  const response = await api.get<ExpensePeriodAllocationRecord[]>(`/expenses/${expenseId}/period-allocations`, { signal })
  return response.data
}

export async function fetchSharedExpenseAllocations(exhibitionId: number, signal?: AbortSignal): Promise<ExpenseAllocationRecord[]> {
  const response = await api.get<ExpenseAllocationRecord[]>(`/exhibitions/${exhibitionId}/expenses/shared-allocations`, { signal })
  return response.data
}

export async function proposeSharedExpenseAllocation(
  expenseId: number,
  driver: AllocationDriver,
  portions: Array<{ exhibitionId: number; driverValue: number | null }>,
): Promise<ExpenseAllocationRecord> {
  const response = await api.post<ExpenseAllocationRecord>(`/expenses/${expenseId}/allocations`, { driver, portions })
  return response.data
}

export async function confirmExpenseAllocation(allocationId: number): Promise<ExpenseAllocationRecord> {
  const response = await api.post<ExpenseAllocationRecord>(`/expense-allocations/${allocationId}/confirm`)
  return response.data
}

export async function rejectExpenseAllocation(allocationId: number): Promise<ExpenseAllocationRecord> {
  const response = await api.post<ExpenseAllocationRecord>(`/expense-allocations/${allocationId}/reject`)
  return response.data
}

export async function fetchFinancialPlans(exhibitionId: number, signal?: AbortSignal): Promise<FinancialPlanRecord[]> {
  const response = await api.get<FinancialPlanRecord[]>(`/exhibitions/${exhibitionId}/financial-plans`, { signal })
  return response.data
}

export async function fetchFinancialPlanById(planId: number, signal?: AbortSignal): Promise<FinancialPlanRecord> {
  const response = await api.get<FinancialPlanRecord>(`/financial-plans/${planId}`, { signal })
  return response.data
}

export async function resolveFinancialPlan(
  exhibitionId: number,
  periodStart: string,
  periodEnd: string,
  selectedPlanId?: number,
  signal?: AbortSignal,
): Promise<FinancialPlanResolution> {
  const response = await api.get<FinancialPlanResolution>(`/exhibitions/${exhibitionId}/financial-plans/resolution`, {
    params: { periodStart, periodEnd, ...(selectedPlanId === undefined ? {} : { selectedPlanId }) },
    signal,
  })
  return response.data
}

export async function approveFinancialPlan(planId: number): Promise<FinancialPlanRecord> {
  const response = await api.post<FinancialPlanRecord>(`/financial-plans/${planId}/approve`)
  return response.data
}

export async function uploadImportWorkbook(file: File, onUploadProgress?: (percent: number) => void): Promise<ImportBatch> {
  const form = new FormData()
  form.append('file', file)
  const response = await api.post<ImportBatch>('/imports', form, {
    onUploadProgress: (event) => {
      if (event.total) onUploadProgress?.(Math.round((event.loaded * 100) / event.total))
    },
  })
  return response.data
}

export async function fetchImportBatch(importId: number, signal?: AbortSignal): Promise<ImportBatch> {
  const response = await api.get<ImportBatch>(`/imports/${importId}`, { signal })
  return response.data
}

export async function fetchImportPreview(importId: number, signal?: AbortSignal): Promise<ImportRow[]> {
  const response = await api.get<ImportRow[]>(`/imports/${importId}/preview`, { signal })
  return response.data
}

export async function correctImportRow(importId: number, rowId: number, fields: Record<string, string | number | null>): Promise<ImportRow> {
  const response = await api.patch<ImportRow>(`/imports/${importId}/rows/${rowId}`, fields)
  return response.data
}

export async function excludeImportRow(importId: number, rowId: number): Promise<ImportRow> {
  const response = await api.post<ImportRow>(`/imports/${importId}/rows/${rowId}/exclude`)
  return response.data
}

export async function confirmImportBatch(importId: number, selectedRowIds: number[]): Promise<ImportBatch> {
  const response = await api.post<ImportBatch>(`/imports/${importId}/confirm`, { selectedRowIds })
  return response.data
}

export async function cancelImportBatch(importId: number): Promise<ImportBatch> {
  const response = await api.post<ImportBatch>(`/imports/${importId}/cancel`)
  return response.data
}
