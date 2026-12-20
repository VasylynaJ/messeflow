import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { ApiClientError, fetchExhibitions } from '../api/client'
import type { Exhibition } from '../api/types'
import { readLastAnalyticsConfiguration } from '../utils/analyticsStorage'

export interface SharedReportingPeriod {
  periodStart: string
  periodEnd: string
}

const SELECTED_EXHIBITION_KEY = 'messeflow.selected-exhibition.v1'
const REPORTING_PERIOD_KEY = 'messeflow.reporting-period.v1'

function previousFullMonth(): SharedReportingPeriod {
  const firstThisMonth = new Date(new Date().getFullYear(), new Date().getMonth(), 1)
  const lastPreviousMonth = new Date(firstThisMonth.getTime() - 86400000)
  const firstPreviousMonth = new Date(lastPreviousMonth.getFullYear(), lastPreviousMonth.getMonth(), 1)
  const iso = (date: Date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
  return { periodStart: iso(firstPreviousMonth), periodEnd: iso(lastPreviousMonth) }
}

function readSelectedExhibitionId(): number | null {
  try {
    const stored = localStorage.getItem(SELECTED_EXHIBITION_KEY)
    if (stored !== null && /^\d+$/.test(stored) && Number(stored) > 0) return Number(stored)
  } catch { /* browser storage may be unavailable */ }
  return readLastAnalyticsConfiguration().value?.exhibitionId ?? null
}

function readReportingPeriod(): SharedReportingPeriod {
  try {
    const raw = localStorage.getItem(REPORTING_PERIOD_KEY)
    if (raw !== null) {
      const value: unknown = JSON.parse(raw)
      if (typeof value === 'object' && value !== null && 'periodStart' in value && 'periodEnd' in value) {
        const periodStart = (value as Record<string, unknown>).periodStart
        const periodEnd = (value as Record<string, unknown>).periodEnd
        const validDate = (date: unknown) => date === '' || (typeof date === 'string'
          && /^\d{4}-\d{2}-\d{2}$/.test(date)
          && !Number.isNaN(Date.parse(`${date}T00:00:00.000Z`))
          && new Date(`${date}T00:00:00.000Z`).toISOString().slice(0, 10) === date)
        if (typeof periodStart === 'string' && typeof periodEnd === 'string'
          && validDate(periodStart) && validDate(periodEnd)
          && (periodStart === '' || periodEnd === '' || periodStart <= periodEnd)) {
          return { periodStart: periodStart as string, periodEnd: periodEnd as string }
        }
      }
    }
  } catch { /* fall through to the existing Analytics configuration */ }
  const analyticsPeriod = readLastAnalyticsConfiguration().value
  return analyticsPeriod
    ? { periodStart: analyticsPeriod.periodStart, periodEnd: analyticsPeriod.periodEnd }
    : previousFullMonth()
}

interface ExhibitionContextValue {
  exhibitions: Exhibition[]
  selectedExhibition: Exhibition | null
  selectedExhibitionId: number | null
  setSelectedExhibitionId: (id: number) => void
  reportingPeriod: SharedReportingPeriod
  setReportingPeriod: (period: SharedReportingPeriod) => void
  loading: boolean
  error: string | null
  reload: () => Promise<void>
}

const ExhibitionContext = createContext<ExhibitionContextValue | null>(null)

export function ExhibitionProvider({ children }: { children: ReactNode }) {
  const [exhibitions, setExhibitions] = useState<Exhibition[]>([])
  const [selectedExhibitionId, setSelectedExhibitionIdState] = useState<number | null>(readSelectedExhibitionId)
  const [reportingPeriod, setReportingPeriodState] = useState<SharedReportingPeriod>(readReportingPeriod)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const reload = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const records = await fetchExhibitions()
      setExhibitions(records)
      setSelectedExhibitionIdState((current) =>
        current !== null && records.some((item) => item.id === current) ? current : records[0]?.id ?? null,
      )
    } catch (reason) {
      setError(reason instanceof ApiClientError ? reason.message : 'Could not load the exhibition catalogue.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (selectedExhibitionId === null || !exhibitions.some((item) => item.id === selectedExhibitionId)) return
    try { localStorage.setItem(SELECTED_EXHIBITION_KEY, String(selectedExhibitionId)) } catch { /* browser storage may be unavailable */ }
  }, [exhibitions, selectedExhibitionId])

  useEffect(() => {
    try { localStorage.setItem(REPORTING_PERIOD_KEY, JSON.stringify(reportingPeriod)) } catch { /* browser storage may be unavailable */ }
  }, [reportingPeriod])

  useEffect(() => {
    void reload()
  }, [reload])

  const selectedExhibition = useMemo(
    () => exhibitions.find((item) => item.id === selectedExhibitionId) ?? null,
    [exhibitions, selectedExhibitionId],
  )

  const setSelectedExhibitionId = useCallback((id: number) => setSelectedExhibitionIdState(id), [])
  const setReportingPeriod = useCallback((period: SharedReportingPeriod) => setReportingPeriodState(period), [])

  return (
    <ExhibitionContext.Provider value={{
      exhibitions,
      selectedExhibition,
      selectedExhibitionId,
      setSelectedExhibitionId,
      reportingPeriod,
      setReportingPeriod,
      loading,
      error,
      reload,
    }}>
      {children}
    </ExhibitionContext.Provider>
  )
}

export function useExhibitions() {
  const context = useContext(ExhibitionContext)
  if (!context) throw new Error('useExhibitions must be used within ExhibitionProvider')
  return context
}
