export const SAVED_REPORTS_KEY = 'messeflow.analytics.saved-reports.v1'
export const LAST_ANALYTICS_CONFIG_KEY = 'messeflow.analytics.last-config.v1'
export const ANALYTICS_CONFIGURATION_CHANGED_EVENT = 'messeflow:analytics-configuration-changed'

export const ANALYTICS_PERIOD_TYPES = ['MONTH', 'QUARTER', 'FULL_EXHIBITION_PERIOD'] as const
export type AnalyticsPeriodType = typeof ANALYTICS_PERIOD_TYPES[number]

export interface AnalyticsConfiguration {
  exhibitionId: number
  periodStart: string
  periodEnd: string
  periodType: AnalyticsPeriodType
  selectedPlanId: number | null
  comparisonExhibitionIds: number[]
}

export interface SavedAnalyticsReport extends AnalyticsConfiguration {
  id: string
  name: string
}

export interface StorageRead<T> {
  value: T
  warning: string | null
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}

function isPositiveId(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value > 0
}

function isDate(value: unknown): value is string {
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return false
  const parsed = new Date(`${value}T00:00:00.000Z`)
  return !Number.isNaN(parsed.getTime()) && parsed.toISOString().slice(0, 10) === value
}

export function isAnalyticsConfiguration(value: unknown): value is AnalyticsConfiguration {
  if (!isObject(value)) return false
  return isPositiveId(value.exhibitionId)
    && isDate(value.periodStart)
    && isDate(value.periodEnd)
    && value.periodStart <= value.periodEnd
    && ANALYTICS_PERIOD_TYPES.includes(value.periodType as AnalyticsPeriodType)
    && (value.selectedPlanId === null || isPositiveId(value.selectedPlanId))
    && Array.isArray(value.comparisonExhibitionIds)
    && value.comparisonExhibitionIds.every(isPositiveId)
    && new Set(value.comparisonExhibitionIds).size === value.comparisonExhibitionIds.length
}

function isSavedReport(value: unknown): value is SavedAnalyticsReport {
  return isObject(value)
    && typeof value.id === 'string'
    && value.id.trim().length > 0
    && typeof value.name === 'string'
    && value.name.trim().length > 0
    && isAnalyticsConfiguration(value)
}

export function readSavedReports(): StorageRead<SavedAnalyticsReport[]> {
  try {
    const raw = localStorage.getItem(SAVED_REPORTS_KEY)
    if (raw === null) return { value: [], warning: null }
    const parsed: unknown = JSON.parse(raw)
    if (!Array.isArray(parsed)) return { value: [], warning: 'Saved Reports data was invalid and has been ignored.' }
    const reports = parsed.filter(isSavedReport)
    const unique = reports.filter((report, index) => reports.findIndex((item) => item.id === report.id) === index)
    return {
      value: unique,
      warning: unique.length !== parsed.length ? 'Some invalid or duplicate Saved Reports were ignored.' : null,
    }
  } catch {
    return { value: [], warning: 'Saved Reports could not be read from this browser’s local storage.' }
  }
}

export function writeSavedReports(reports: SavedAnalyticsReport[]): boolean {
  try {
    localStorage.setItem(SAVED_REPORTS_KEY, JSON.stringify(reports))
    return true
  } catch {
    return false
  }
}

export function readLastAnalyticsConfiguration(): StorageRead<AnalyticsConfiguration | null> {
  try {
    const raw = sessionStorage.getItem(LAST_ANALYTICS_CONFIG_KEY)
    if (raw === null) return { value: null, warning: null }
    const parsed: unknown = JSON.parse(raw)
    return isAnalyticsConfiguration(parsed)
      ? { value: parsed, warning: null }
      : { value: null, warning: 'The previous Analytics configuration was invalid and was ignored.' }
  } catch {
    return { value: null, warning: 'The previous Analytics configuration could not be read from this session.' }
  }
}

export function writeLastAnalyticsConfiguration(configuration: AnalyticsConfiguration): boolean {
  try {
    sessionStorage.setItem(LAST_ANALYTICS_CONFIG_KEY, JSON.stringify(configuration))
    if (typeof window !== 'undefined') window.dispatchEvent(new Event(ANALYTICS_CONFIGURATION_CHANGED_EVENT))
    return true
  } catch {
    return false
  }
}
