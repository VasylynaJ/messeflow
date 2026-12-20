import { useEffect, useMemo, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { Activity, AlertCircle, BarChart3, Building2, FolderOpen, Pencil, RefreshCw, Save, Trash2, Wallet, X } from 'lucide-react'
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { ApiClientError, compareExhibitions, fetchAnalytics } from '../api/client'
import type { CombinedMetric, DataCompleteness, ExhibitionComparisonResponse, FinancialAnalytics, PlanActualMeasure } from '../api/types'
import { MetricCard, formatAmount, formatCompactCurrency } from '../components/MetricCard'
import { useExhibitions } from '../context/ExhibitionContext'
import {
  ANALYTICS_PERIOD_TYPES,
  readLastAnalyticsConfiguration,
  readSavedReports,
  writeLastAnalyticsConfiguration,
  writeSavedReports,
} from '../utils/analyticsStorage'
import type { AnalyticsConfiguration, AnalyticsPeriodType, SavedAnalyticsReport } from '../utils/analyticsStorage'

const CURRENCY = 'EUR'
const PERIOD_TYPES = ANALYTICS_PERIOD_TYPES

function errorText(reason: unknown) { return reason instanceof ApiClientError ? reason.message : 'The analytics request could not be completed.' }
function dateLabel(value: string) { return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(`${value}T12:00:00`)) }
function completenessLabel(value: DataCompleteness) { return value.replaceAll('_', ' ') }
function currency(value: number | null | undefined) { return value === null || value === undefined ? 'Unavailable' : formatAmount(value, CURRENCY) }
function percent(value: number | null) { return value === null ? 'Not available' : `${new Intl.NumberFormat('de-DE', { maximumFractionDigits: 2 }).format(value)}%` }
function pendingNote(value: number | null) { return value === null ? null : `Pending: ${currency(value)}` }

function achievementText(analytics: FinancialAnalytics) {
  const achievement = analytics.financialPlanAchievement
  if (achievement.status === 'PERCENTAGE' && achievement.percentage !== null) return percent(achievement.percentage)
  if (achievement.status === 'ABSOLUTE_VARIANCE' && achievement.absoluteVariance !== null) return currency(achievement.absoluteVariance)
  return null
}

function achievementDescription(analytics: FinancialAnalytics) {
  const achievement = analytics.financialPlanAchievement
  if (achievement.status === 'AMBIGUOUS') return 'Multiple Approved plans match. Select one explicitly to calculate achievement.'
  if (achievement.status === 'NO_DATA') return 'No matching Approved Financial Plan is available for this period.'
  if (achievement.status === 'PERIOD_MISMATCH') return 'No Approved Financial Plan matches both period boundaries.'
  return achievement.message ?? 'Financial Plan Achievement is unavailable for this period.'
}

function Completeness({ value }: { value: DataCompleteness }) {
  return <span className={`status-label status-${value.toLowerCase()}`}><i />{completenessLabel(value)}</span>
}

function FinanceChart({ title, subtitle, data, series }: { title: string; subtitle: string; data: Array<Record<string, string | number | null>>; series: Array<{ key: string; label: string; color: string }> }) {
  const hasData = data.some((row) => series.some(({ key }) => typeof row[key] === 'number'))
  return <section className="analytics-chart-card card-surface">
    <div className="analytics-card-heading"><div><h3>{title}</h3><p>{subtitle}</p></div><span className="card-heading-icon"><BarChart3 size={17} /></span></div>
    {!hasData ? <div className="analytics-chart-empty"><strong>Chart unavailable</strong><p>Required actual or planned values are not available from the analytics API.</p></div> : <div className="analytics-chart-wrap"><ResponsiveContainer width="100%" height="100%"><BarChart data={data} margin={{ top: 8, right: 12, left: 8, bottom: 4 }}>
      <CartesianGrid vertical={false} stroke="var(--border-subtle)" strokeDasharray="4 4" />
      <XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fill: '#929DAC', fontSize: 10 }} />
      <YAxis axisLine={false} tickLine={false} tick={{ fill: '#929DAC', fontSize: 9 }} tickFormatter={formatCompactCurrency} />
      <Tooltip formatter={(value) => [typeof value === 'number' ? currency(value) : 'Unavailable', '']} cursor={{ fill: '#222B36' }} />
      {series.map((item) => <Bar key={item.key} dataKey={item.key} name={item.label} fill={item.color} radius={[4, 4, 0, 0]} maxBarSize={54} />)}
      {series.length > 1 && <Legend wrapperStyle={{ fontSize: 10 }} />}
    </BarChart></ResponsiveContainer></div>}
  </section>
}

function deviationDirection(measure: PlanActualMeasure) {
  if (!measure.direction) return 'Unavailable'
  return measure.direction.replaceAll('_', ' ')
}

function newReportId() {
  return typeof crypto !== 'undefined' && 'randomUUID' in crypto
    ? crypto.randomUUID()
    : `${Date.now()}-${Math.random().toString(36).slice(2)}`
}

export function FinancialAnalyticsPage() {
  const { exhibitions, selectedExhibition, selectedExhibitionId, setSelectedExhibitionId, reportingPeriod, setReportingPeriod, loading: exhibitionsLoading, error: exhibitionsError, reload: reloadExhibitions } = useExhibitions()
  const [savedRead] = useState(readSavedReports)
  const [sessionRead] = useState(readLastAnalyticsConfiguration)
  const [savedReports, setSavedReports] = useState(savedRead.value)
  const [storageWarning, setStorageWarning] = useState(savedRead.warning ?? sessionRead.warning)
  const [configurationNotice, setConfigurationNotice] = useState<string | null>(null)
  const [sessionReady, setSessionReady] = useState(false)
  const restoreStartedRef = useRef(false)
  const previousExhibitionIdRef = useRef<number | null>(null)
  const ignoreNextExhibitionResetRef = useRef<number | null>(null)
  const { periodStart, periodEnd } = reportingPeriod
  const [periodType, setPeriodType] = useState<AnalyticsPeriodType>(sessionRead.value?.periodType ?? 'MONTH')
  const [selectedPlanId, setSelectedPlanId] = useState<number | undefined>(sessionRead.value?.selectedPlanId ?? undefined)
  const [analytics, setAnalytics] = useState<FinancialAnalytics | null>(null)
  const [analyticsLoading, setAnalyticsLoading] = useState(false)
  const [analyticsError, setAnalyticsError] = useState<string | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const [comparisonIds, setComparisonIds] = useState<number[]>(sessionRead.value?.comparisonExhibitionIds ?? [])
  const [comparisonPlans, setComparisonPlans] = useState<Record<number, number>>({})
  const [comparison, setComparison] = useState<ExhibitionComparisonResponse | null>(null)
  const [comparisonLoading, setComparisonLoading] = useState(false)
  const [comparisonError, setComparisonError] = useState<string | null>(null)
  const [comparisonRefreshKey, setComparisonRefreshKey] = useState(0)
  const [activeReportId, setActiveReportId] = useState<string | null>(null)
  const [reportDialog, setReportDialog] = useState<'save' | 'rename' | null>(null)
  const [reportName, setReportName] = useState('')
  const [editingReportId, setEditingReportId] = useState<string | null>(null)
  const [reportError, setReportError] = useState<string | null>(null)

  useEffect(() => {
    if (exhibitionsLoading) return
    if (!restoreStartedRef.current) {
      restoreStartedRef.current = true
      const last = sessionRead.value
      if (last) {
        const availableComparisonIds = last.comparisonExhibitionIds.filter((id) => exhibitions.some((item) => item.id === id))
        if (last.exhibitionId === selectedExhibitionId && exhibitions.some((item) => item.id === selectedExhibitionId)) {
          if (availableComparisonIds.length !== last.comparisonExhibitionIds.length) setConfigurationNotice('Some exhibitions from the previous comparison are no longer in the catalogue and were removed.')
          setComparisonIds(availableComparisonIds)
          previousExhibitionIdRef.current = selectedExhibitionId
          setSessionReady(true)
          return
        }
        setComparisonIds(selectedExhibitionId === null ? [] : [selectedExhibitionId])
        setSelectedPlanId(undefined)
        if (!exhibitions.some((item) => item.id === last.exhibitionId)) setConfigurationNotice('The exhibition in the previous Analytics configuration is no longer in the catalogue. The currently selected exhibition is shown instead.')
      }
      previousExhibitionIdRef.current = selectedExhibitionId
      setSessionReady(true)
      return
    }

    if (previousExhibitionIdRef.current === selectedExhibitionId) return
    if (ignoreNextExhibitionResetRef.current === selectedExhibitionId) {
      ignoreNextExhibitionResetRef.current = null
      previousExhibitionIdRef.current = selectedExhibitionId
      return
    }
    previousExhibitionIdRef.current = selectedExhibitionId
    setSelectedPlanId(undefined)
    setAnalytics(null)
    setComparison(null)
    setComparisonPlans({})
    setComparisonIds(selectedExhibitionId === null ? [] : [selectedExhibitionId])
    setActiveReportId(null)
  }, [exhibitions, exhibitionsLoading, selectedExhibitionId, sessionRead.value])

  useEffect(() => {
    if (!sessionReady || selectedExhibitionId === null || !exhibitions.some((item) => item.id === selectedExhibitionId)) return
    const configuration: AnalyticsConfiguration = {
      exhibitionId: selectedExhibitionId,
      periodStart,
      periodEnd,
      periodType,
      selectedPlanId: selectedPlanId ?? null,
      comparisonExhibitionIds: comparisonIds,
    }
    if (!writeLastAnalyticsConfiguration(configuration)) setStorageWarning('The previous Analytics configuration could not be saved to this browser session.')
  }, [comparisonIds, exhibitions, periodEnd, periodStart, periodType, selectedExhibitionId, selectedPlanId, sessionReady])

  useEffect(() => {
    if (!sessionReady || selectedExhibitionId === null) { setAnalytics(null); return }
    const controller = new AbortController()
    setAnalyticsLoading(true)
    setAnalyticsError(null)
    void fetchAnalytics(selectedExhibitionId, selectedPlanId, controller.signal, { periodStart, periodEnd, periodType })
      .then((result) => {
        if (selectedPlanId !== undefined && result.financialPlanAchievement.selectedPlanId !== selectedPlanId && result.approvedPlan?.id !== selectedPlanId) {
          setConfigurationNotice('The previously selected Financial Plan is no longer eligible for this period. Analytics was reloaded without it.')
          setActiveReportId(null)
          setSelectedPlanId(undefined)
          return
        }
        setAnalytics(result)
      })
      .catch((reason: unknown) => {
        if (controller.signal.aborted) return
        if (selectedPlanId !== undefined && reason instanceof ApiClientError && (reason.status === 400 || reason.status === 404)) {
          setConfigurationNotice('The previously selected Financial Plan is no longer available for this period. Analytics was reloaded without it.')
          setActiveReportId(null)
          setSelectedPlanId(undefined)
          return
        }
        setAnalytics(null)
        setAnalyticsError(errorText(reason))
      })
      .finally(() => { if (!controller.signal.aborted) setAnalyticsLoading(false) })
    return () => controller.abort()
  }, [selectedExhibitionId, selectedPlanId, periodStart, periodEnd, periodType, refreshKey, sessionReady])

  function changePeriodStart(value: string) { setReportingPeriod({ ...reportingPeriod, periodStart: value }); setSelectedPlanId(undefined); setComparison(null); setComparisonPlans({}); setConfigurationNotice(null); setActiveReportId(null) }
  function changePeriodEnd(value: string) { setReportingPeriod({ ...reportingPeriod, periodEnd: value }); setSelectedPlanId(undefined); setComparison(null); setComparisonPlans({}); setConfigurationNotice(null); setActiveReportId(null) }
  function refreshAnalytics() { setRefreshKey((key) => key + 1) }

  function persistReports(next: SavedAnalyticsReport[]) {
    if (!writeSavedReports(next)) {
      setReportError('Saved Reports could not be written to this browser’s local storage.')
      return false
    }
    setSavedReports(next)
    setStorageWarning(null)
    setReportError(null)
    return true
  }

  function beginSaveReport() {
    setReportName('')
    setEditingReportId(null)
    setReportError(null)
    setReportDialog('save')
  }

  function beginRenameReport(report: SavedAnalyticsReport) {
    setReportName(report.name)
    setEditingReportId(report.id)
    setReportError(null)
    setReportDialog('rename')
  }

  function submitReportName(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const name = reportName.trim()
    if (!name) { setReportError('Enter a name for this report.'); return }
    if (reportDialog === 'rename' && editingReportId) {
      const next = savedReports.map((report) => report.id === editingReportId ? { ...report, name } : report)
      if (persistReports(next)) setReportDialog(null)
      return
    }
    if (selectedExhibitionId === null) { setReportError('Select an Exhibition before saving a report.'); return }
    let id = newReportId()
    while (savedReports.some((report) => report.id === id)) id = newReportId()
    const report: SavedAnalyticsReport = {
      id,
      name,
      exhibitionId: selectedExhibitionId,
      periodStart,
      periodEnd,
      periodType,
      selectedPlanId: selectedPlanId ?? null,
      comparisonExhibitionIds: comparisonIds,
    }
    if (persistReports([report, ...savedReports])) {
      setActiveReportId(id)
      setReportDialog(null)
    }
  }

  function openSavedReport(report: SavedAnalyticsReport) {
    if (!exhibitions.some((item) => item.id === report.exhibitionId)) {
      setConfigurationNotice(`Saved report “${report.name}” cannot be opened because its Exhibition is no longer in the catalogue.`)
      return
    }
    const availableComparisonIds = report.comparisonExhibitionIds.filter((id) => exhibitions.some((item) => item.id === id))
    setConfigurationNotice(availableComparisonIds.length !== report.comparisonExhibitionIds.length
      ? 'Some Exhibitions saved for comparison are no longer in the catalogue and were removed.'
      : null)
    setReportingPeriod({ periodStart: report.periodStart, periodEnd: report.periodEnd })
    setPeriodType(report.periodType)
    setSelectedPlanId(report.selectedPlanId ?? undefined)
    setComparisonIds(availableComparisonIds)
    setComparisonPlans({})
    setComparison(null)
    setComparisonError(null)
    setAnalytics(null)
    setAnalyticsError(null)
    setActiveReportId(report.id)
    if (availableComparisonIds.length >= 2) setComparisonRefreshKey((key) => key + 1)
    if (selectedExhibitionId !== report.exhibitionId) {
      ignoreNextExhibitionResetRef.current = report.exhibitionId
      setSelectedExhibitionId(report.exhibitionId)
    }
  }

  function deleteSavedReport(report: SavedAnalyticsReport) {
    if (!window.confirm(`Delete the saved report “${report.name}”?`)) return
    if (persistReports(savedReports.filter((item) => item.id !== report.id)) && activeReportId === report.id) setActiveReportId(null)
  }

  const singleChart = useMemo(() => analytics ? [
    { name: 'Revenue', amount: analytics.revenue.value },
    { name: 'Operating Expenses', amount: analytics.operatingExpenses.value },
  ] : [], [analytics])
  const planChart = useMemo(() => analytics ? [
    { name: 'Revenue', actual: analytics.plannedVsActualRevenue.actual, planned: analytics.plannedVsActualRevenue.planned },
    { name: 'Operating Expenses', actual: analytics.plannedVsActualOperatingExpenses.actual, planned: analytics.plannedVsActualOperatingExpenses.planned },
    { name: 'Operating Profit', actual: analytics.plannedVsActualOperatingProfit.actual, planned: analytics.plannedVsActualOperatingProfit.planned },
  ] : [], [analytics])
  const profitChart = useMemo(() => analytics ? [{ name: 'Operating Profit', actual: analytics.plannedVsActualOperatingProfit.actual, planned: analytics.plannedVsActualOperatingProfit.planned }] : [], [analytics])

  async function runComparison() {
    if (comparisonIds.length < 2) { setComparisonError('Select at least two exhibitions to compare.'); return }
    setComparisonLoading(true); setComparisonError(null); setComparison(null)
    try {
      const selectedPlanIds: Record<number, number> = {}
      for (const [id, planId] of Object.entries(comparisonPlans)) selectedPlanIds[Number(id)] = planId
      const result = await compareExhibitions({
        exhibitions: comparisonIds.map((exhibitionId) => ({ exhibitionId, periodStart, periodEnd, periodType })),
        ...(Object.keys(selectedPlanIds).length ? { selectedPlanIds } : {}),
      })
      setComparison(result)
    } catch (reason) { setComparisonError(errorText(reason)) }
    finally { setComparisonLoading(false) }
  }

  useEffect(() => {
    if (comparisonRefreshKey > 0 && sessionReady && comparisonIds.length >= 2) void runComparison()
  }, [comparisonRefreshKey, sessionReady])

  function toggleComparison(id: number) {
    setComparisonIds((current) => current.includes(id) ? current.filter((value) => value !== id) : [...current, id])
    setComparison(null); setComparisonPlans((current) => { const next = { ...current }; delete next[id]; return next }); setActiveReportId(null)
  }

  const ambiguousComparison = comparison?.exhibitions.filter((item) => item.financialPlanAchievement.status === 'AMBIGUOUS' && item.financialPlanAchievement.candidatePlans.length > 1) ?? []
  const activeReport = savedReports.find((report) => report.id === activeReportId)
    ?? savedReports.find((report) => selectedExhibitionId === report.exhibitionId
      && periodStart === report.periodStart
      && periodEnd === report.periodEnd
      && periodType === report.periodType
      && (selectedPlanId ?? null) === report.selectedPlanId
      && comparisonIds.length === report.comparisonExhibitionIds.length
      && comparisonIds.every((id) => report.comparisonExhibitionIds.includes(id)))
    ?? null
  const deviations = analytics ? [
    { label: 'Revenue', measure: analytics.deviationAnalysis.revenue },
    { label: 'Operating Expenses', measure: analytics.deviationAnalysis.operatingExpenses },
    { label: 'Operating Profit', measure: analytics.deviationAnalysis.operatingProfit },
  ] : []

  return <div className="financial-analytics-page">
    <section className="welcome-row"><div><p className="section-kicker">FINANCIAL PERFORMANCE</p><h2>Financial Analytics</h2><p className="welcome-copy">Review confirmed performance, plan variances and exhibition comparability.</p></div>{analytics?.financialDataSynthetic && <span className="synthetic-pill">SYNTHETIC DATA</span>}</section>

    <section className="analytics-period-card card-surface">
      <div className="analytics-card-heading"><div><h3>Reporting period</h3><p>All analysis uses the selected period boundaries and backend period rules.</p></div><span className="period-icon"><Activity size={16} /></span></div>
      <div className="analytics-controls">
        <label>Start date<input type="date" required max={periodEnd || undefined} value={periodStart} onChange={(event) => changePeriodStart(event.target.value)} /></label>
        <label>End date<input type="date" required min={periodStart || undefined} value={periodEnd} onChange={(event) => changePeriodEnd(event.target.value)} /></label>
        <label>Period type<select value={periodType} onChange={(event) => { setPeriodType(event.target.value as AnalyticsPeriodType); setSelectedPlanId(undefined); setComparison(null); setComparisonPlans({}); setConfigurationNotice(null); setActiveReportId(null) }}>{PERIOD_TYPES.map((type) => <option value={type} key={type}>{type.replaceAll('_', ' ')}</option>)}</select></label>
        <button type="button" className="button button-secondary" onClick={beginSaveReport} disabled={selectedExhibitionId === null || !periodStart || !periodEnd || periodEnd < periodStart}><Save size={14} /> Save report</button>
        <button type="button" className="button button-primary" onClick={refreshAnalytics} disabled={analyticsLoading || !periodStart || !periodEnd || periodEnd < periodStart}><RefreshCw size={14} /> Refresh analytics</button>
      </div>
      {selectedExhibition && <p className="analytics-context">Exhibition: <strong>{selectedExhibition.name}</strong> <span className="code-chip">{selectedExhibition.code}</span> · {periodStart && periodEnd ? `${dateLabel(periodStart)} – ${dateLabel(periodEnd)}` : 'Choose a complete reporting period'}</p>}
    </section>

    {storageWarning && <div className="import-alert import-alert-warning" role="status"><AlertCircle size={16} />{storageWarning}</div>}
    {configurationNotice && <div className="import-alert import-alert-warning" role="status"><AlertCircle size={16} />{configurationNotice}<button type="button" className="table-action-button" onClick={() => setConfigurationNotice(null)} aria-label="Dismiss configuration notice"><X size={14} /></button></div>}

    <section className="saved-reports-card card-surface">
      <div className="analytics-card-heading"><div><h3>Saved Reports</h3><p>Saved configurations are private to this browser profile. Opening a report loads fresh analytics from the backend.</p></div><span className="card-heading-icon"><FolderOpen size={17} /></span></div>
      {activeReport && <p className="saved-report-current">Currently loaded: <strong>{activeReport.name}</strong></p>}
      {savedReports.length === 0 ? <p className="analytics-inline-note">No saved reports yet. Set the exhibition and reporting period, then choose Save report.</p> : <div className="saved-report-list">{savedReports.map((report) => {
        const reportExhibition = exhibitions.find((item) => item.id === report.exhibitionId)
        return <article className={`saved-report-row${activeReport?.id === report.id ? ' is-active' : ''}`} key={report.id}>
          <div className="saved-report-info"><div className="saved-report-name">{report.name}{activeReport?.id === report.id && <span>Loaded</span>}</div><p>{reportExhibition ? `${reportExhibition.name} · ${reportExhibition.code}` : 'Exhibition no longer in catalogue'} · {dateLabel(report.periodStart)} – {dateLabel(report.periodEnd)} · {report.periodType.replaceAll('_', ' ')}</p><small>{report.comparisonExhibitionIds.length} comparison Exhibition{report.comparisonExhibitionIds.length === 1 ? '' : 's'}{report.selectedPlanId === null ? '' : ` · selected Plan ID ${report.selectedPlanId}`}</small></div>
          <div className="saved-report-actions"><button type="button" className="button button-secondary" onClick={() => openSavedReport(report)} disabled={!reportExhibition}><FolderOpen size={14} /> Open</button><button type="button" className="button button-quiet" onClick={() => beginRenameReport(report)}><Pencil size={14} /> Rename</button><button type="button" className="button button-quiet saved-report-delete" onClick={() => deleteSavedReport(report)}><Trash2 size={14} /> Delete</button></div>
          {!reportExhibition && <small className="saved-report-unavailable">This report cannot be opened until its Exhibition is available again.</small>}
        </article>
      })}</div>}
    </section>

    {exhibitionsLoading && <div className="state-panel compact" role="status"><span className="spinner" />Loading exhibition catalogue…</div>}
    {!exhibitionsLoading && exhibitionsError && <div className="state-panel error-panel" role="alert"><span className="state-icon error-icon"><AlertCircle size={20} /></span><div><strong>Exhibition catalogue unavailable</strong><p>{exhibitionsError}</p></div><button type="button" className="button button-secondary" onClick={() => void reloadExhibitions()}><RefreshCw size={14} /> Retry</button></div>}
    {!exhibitionsLoading && !exhibitionsError && exhibitions.length === 0 && <div className="state-panel" role="status"><Building2 size={18} />No exhibitions are available in the catalogue.</div>}
    {selectedExhibitionId === null && !exhibitionsLoading && !exhibitionsError && exhibitions.length > 0 && <div className="state-panel" role="status"><Building2 size={18} />Select an Exhibition to view analytics.</div>}
    {analyticsLoading && <div className="state-panel compact" role="status"><span className="spinner" />Loading analytics…</div>}
    {!analyticsLoading && analyticsError && <div className="state-panel error-panel" role="alert"><span className="state-icon error-icon"><AlertCircle size={20} /></span><div><strong>Analytics unavailable</strong><p>{analyticsError}</p></div><button type="button" className="button button-secondary" onClick={refreshAnalytics}><RefreshCw size={14} /> Retry</button></div>}

    {!analyticsLoading && analytics && <>
      {analytics.financialDataSynthetic && <div className="synthetic-banner"><span className="synthetic-dot" /><span><strong>Synthetic demo data</strong> — this Exhibition’s financial data is classified as synthetic.</span></div>}
      <div className="metrics-grid analytics-metrics-grid">
        <MetricCard title="Revenue" icon={<span>€</span>} metric={analytics.revenue} currency={CURRENCY} accent="teal" />
        <MetricCard title="Operating Expenses" icon={<span>€</span>} metric={analytics.operatingExpenses} currency={CURRENCY} accent="amber" />
        <MetricCard title="Operating Profit" icon={<Wallet size={18} />} metric={analytics.operatingProfit} currency={CURRENCY} accent="navy" />
        <MetricCard title="Financial Plan Achievement" icon={<BarChart3 size={18} />} displayValue={achievementText(analytics)} unavailableMessage={achievementDescription(analytics)} note={analytics.financialPlanAchievement.status === 'ABSOLUTE_VARIANCE' ? 'Absolute variance; percentage achievement is not calculated.' : undefined} accent="violet" />
      </div>

      <section className="analytics-plan-card card-surface">
        <div className="analytics-card-heading"><div><h3>Financial Plan</h3><p>Approved plan selected by the backend for this exact reporting period.</p></div><span className={`plan-eligibility ${analytics.approvedPlan ? 'plan-eligibility-eligible' : ''}`}>{analytics.approvedPlan ? 'APPROVED PLAN' : 'NO PLAN SELECTED'}</span></div>
        {analytics.approvedPlan ? <div className="analytics-plan-details"><strong>{analytics.approvedPlan.planId}</strong><span>Revenue {currency(analytics.approvedPlan.plannedRevenue)}</span><span>Operating Expenses {currency(analytics.approvedPlan.plannedOperatingExpenses)}</span><span>Operating Profit {currency(analytics.approvedPlan.plannedOperatingProfit)}</span></div> : <p className="analytics-inline-note">{achievementDescription(analytics)}</p>}
        {analytics.financialPlanAchievement.status === 'AMBIGUOUS' && analytics.financialPlanAchievement.candidatePlans.length > 1 && <div className="analytics-plan-choice"><label htmlFor="analytics-plan-select">Matching Approved plans</label><select id="analytics-plan-select" value={selectedPlanId ?? ''} onChange={(event) => { setConfigurationNotice(null); setActiveReportId(null); setSelectedPlanId(event.target.value ? Number(event.target.value) : undefined) }}><option value="">Choose a plan explicitly</option>{analytics.financialPlanAchievement.candidatePlans.map((plan) => <option key={plan.id} value={plan.id}>{plan.planId}</option>)}</select><p>No plan is selected automatically. Choosing a plan reloads analytics with that explicit selection.</p></div>}
      </section>

      <section className="analytics-section-heading"><div><h3>Planned vs Actual</h3><p>Values and variances are supplied by the backend analytics response.</p></div>{analytics.periodType && <span className="period-type-chip">{analytics.periodType.replaceAll('_', ' ')}</span>}</section>
      <div className="analytics-charts-grid">
        <FinanceChart title="Revenue vs Operating Expenses" subtitle="Actual confirmed values for the selected period" data={singleChart} series={[{ key: 'amount', label: 'Actual', color: '#36C6B0' }]} />
        <FinanceChart title="Planned vs Actual" subtitle="Backend plan and actual measures by financial category" data={planChart} series={[{ key: 'planned', label: 'Planned', color: '#687485' }, { key: 'actual', label: 'Actual', color: '#36C6B0' }]} />
        <FinanceChart title="Operating Profit" subtitle="Actual and approved planned Operating Profit" data={profitChart} series={[{ key: 'planned', label: 'Planned', color: '#687485' }, { key: 'actual', label: 'Actual', color: '#6C9FE8' }]} />
      </div>
      <div className="analytics-quality-note"><span>Revenue completeness: <Completeness value={analytics.revenue.completeness} /></span><span>Operating Expenses: <Completeness value={analytics.operatingExpenses.completeness} /></span><span>Operating Profit: <Completeness value={analytics.operatingProfit.completeness} /></span><span>Pending amounts remain separate from confirmed values.</span></div>

      <section className="analytics-deviation-card card-surface">
        <div className="analytics-card-heading"><div><h3>Deviation Analysis</h3><p>Deviation amounts and percentages follow backend direction and calculation rules.</p></div></div>
        <div className="analytics-table-scroll"><table className="analytics-table"><thead><tr><th>Measure</th><th>Actual</th><th>Planned</th><th>Deviation</th><th>Percentage</th><th>Direction</th></tr></thead><tbody>{deviations.map(({ label, measure }) => <tr key={label}><td><strong>{label}</strong></td><td>{currency(measure.actual)}</td><td>{currency(measure.planned)}</td><td>{currency(measure.variance)}</td><td>{percent(measure.percentageDeviation)}</td><td>{deviationDirection(measure)}</td></tr>)}</tbody></table></div>
        {deviations.some(({ measure }) => measure.message) && <div className="analytics-notes">{deviations.filter(({ measure }) => measure.message).map(({ label, measure }) => <p key={label}><strong>{label}:</strong> {measure.message}</p>)}</div>}
      </section>
      {analytics.warnings.length > 0 && <div className="warnings-box analytics-warnings"><strong>Analytics warnings</strong>{analytics.warnings.map((warning, index) => <p key={`${index}-${warning}`}>{warning}</p>)}</div>}
    </>}

    <section className="analytics-comparison-card card-surface">
      <div className="analytics-card-heading"><div><h3>Exhibition Comparison</h3><p>Compare the selected reporting period across multiple catalogue Exhibitions.</p></div><span className="card-heading-icon"><Building2 size={17} /></span></div>
      <div className="analytics-exhibition-picker">{exhibitions.map((exhibition) => <label key={exhibition.id} className="analytics-exhibition-option"><input type="checkbox" checked={comparisonIds.includes(exhibition.id)} onChange={() => toggleComparison(exhibition.id)} /><span><strong>{exhibition.name}</strong><small>{exhibition.code}{exhibition.financialDataSynthetic ? ' · Synthetic data' : ''}</small></span></label>)}</div>
      <div className="analytics-comparison-actions"><span>{comparisonIds.length} selected</span><button type="button" className="button button-primary" onClick={() => void runComparison()} disabled={comparisonLoading || comparisonIds.length < 2 || !periodStart || !periodEnd || periodEnd < periodStart}>{comparisonLoading ? 'Comparing…' : 'Compare exhibitions'}</button></div>
      {comparisonError && <p className="inline-error" role="alert">{comparisonError}</p>}
      {comparisonLoading && <div className="inline-loading" role="status"><span className="spinner" />Comparing exhibitions…</div>}
      {comparison && <div className="comparison-results">
        {!comparison.financiallyComparable && <div className="import-alert import-alert-warning"><AlertCircle size={16} /><strong>Selected exhibitions are not fully comparable.</strong></div>}
        {comparison.allFinancialDataSynthetic && <div className="synthetic-banner"><span className="synthetic-dot" /><span>All compared Exhibition data is classified as synthetic.</span></div>}
        {comparison.warnings.length > 0 && <div className="warnings-box analytics-warnings"><strong>Comparability warnings</strong>{comparison.warnings.map((warning, index) => <p key={`${index}-${warning}`}>{warning}</p>)}</div>}
        <div className="analytics-table-scroll"><table className="analytics-table"><thead><tr><th>Exhibition</th><th>Revenue</th><th>Operating Expenses</th><th>Operating Profit</th><th>Plan Achievement</th><th>Completeness</th></tr></thead><tbody>{comparison.exhibitions.map((item) => <tr key={item.exhibitionId}><td><strong>{item.exhibitionName}</strong><small>{item.exhibitionCode}{item.financialDataSynthetic ? ' · Synthetic' : ''}</small></td><td>{currency(item.revenue.value)}<small>{completenessLabel(item.revenue.completeness)}</small>{pendingNote(item.revenue.pendingConfirmationValue) && <small>{pendingNote(item.revenue.pendingConfirmationValue)}</small>}</td><td>{currency(item.operatingExpenses.value)}<small>{completenessLabel(item.operatingExpenses.completeness)}</small>{pendingNote(item.operatingExpenses.pendingConfirmationValue) && <small>{pendingNote(item.operatingExpenses.pendingConfirmationValue)}</small>}{pendingNote(item.operatingExpenses.pendingAllocationValue) && <small>{pendingNote(item.operatingExpenses.pendingAllocationValue)}</small>}</td><td>{currency(item.operatingProfit.value)}<small>{completenessLabel(item.operatingProfit.completeness)}</small></td><td>{achievementText(item) ?? 'Unavailable'}<small>{item.financialPlanAchievement.status.replaceAll('_', ' ')}</small></td><td>{item.financiallyComparable ? 'Comparable' : 'See warnings'}</td></tr>)}</tbody></table></div>
        {ambiguousComparison.length > 0 && <div className="analytics-ambiguous-plans"><strong>Explicit plan selection required for Financial Plan Achievement</strong><p>Ambiguous plans are not selected automatically. Choose a matching plan for each Exhibition, then rerun the comparison.</p>{ambiguousComparison.map((item) => <label key={item.exhibitionId}>{item.exhibitionName}<select value={comparisonPlans[item.exhibitionId] ?? ''} onChange={(event) => setComparisonPlans((current) => { const next = { ...current }; if (event.target.value) next[item.exhibitionId] = Number(event.target.value); else delete next[item.exhibitionId]; return next })}><option value="">No selection</option>{item.financialPlanAchievement.candidatePlans.map((plan) => <option key={plan.id} value={plan.id}>{plan.planId}</option>)}</select></label>)}</div>}
        <div className="analytics-combined-grid">{[
          { title: 'Combined Actual Operating Profit', metric: comparison.combinedActualOperatingProfit, formatter: (metric: CombinedMetric) => currency(metric.value) },
          { title: 'Combined Financial Plan Achievement', metric: comparison.combinedFinancialPlanAchievement, formatter: (metric: CombinedMetric) => metric.value === null ? 'Unavailable' : percent(metric.value) },
          { title: 'Combined Absolute Variance', metric: comparison.combinedAbsoluteVariance, formatter: (metric: CombinedMetric) => currency(metric.value) },
        ].map(({ title, metric, formatter }) => <div className="analytics-combined-metric" key={title}><span>{title}</span><strong>{formatter(metric)}</strong><small>{metric.complete ? 'Complete' : 'Incomplete'} · {metric.includedExhibitionIds.length} included · {metric.status.replaceAll('_', ' ')}</small>{metric.message && <small>{metric.message}</small>}</div>)}</div>
        {[
          { title: 'Operating Profit exclusions', metric: comparison.combinedActualOperatingProfit },
          { title: 'Plan Achievement exclusions', metric: comparison.combinedFinancialPlanAchievement },
          { title: 'Plan Variance exclusions', metric: comparison.combinedAbsoluteVariance },
        ].some(({ metric }) => metric.excludedExhibitions.length > 0) && <div className="analytics-exclusions"><strong>Excluded exhibitions and reasons</strong>{[
          { title: 'Operating Profit', metric: comparison.combinedActualOperatingProfit },
          { title: 'Plan Achievement', metric: comparison.combinedFinancialPlanAchievement },
          { title: 'Plan Variance', metric: comparison.combinedAbsoluteVariance },
        ].flatMap(({ title, metric }) => metric.excludedExhibitions.map((excluded) => <p key={`${title}-${excluded.exhibitionId}`}><strong>{excluded.exhibitionCode} · {title}:</strong> {excluded.reason}</p>))}</div>}
      </div>}
      {!comparison && !comparisonLoading && <p className="analytics-inline-note">Select at least two exhibitions and run a comparison. The API returns comparison warnings and explicit exclusions when totals cannot be combined.</p>}
    </section>

    {reportDialog && <div className="revenue-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setReportDialog(null) }}><section className="approval-confirmation-modal saved-report-modal" role="dialog" aria-modal="true" aria-labelledby="saved-report-dialog-title"><div className="revenue-modal-heading"><div><p className="section-kicker">LOCAL REPORT CONFIGURATION</p><h2 id="saved-report-dialog-title">{reportDialog === 'rename' ? 'Rename saved report' : 'Save analytics report'}</h2></div><button type="button" className="table-action-button" onClick={() => setReportDialog(null)} aria-label="Close dialog"><X size={17} /></button></div><form onSubmit={submitReportName}><label className="saved-report-name-input">Report name<input autoFocus value={reportName} onChange={(event) => setReportName(event.target.value)} placeholder="For example, ITB monthly review" /></label>{reportError && <p className="inline-error" role="alert">{reportError}</p>}<div className="approval-modal-actions"><button type="button" className="button button-secondary" onClick={() => setReportDialog(null)}>Cancel</button><button type="submit" className="button button-primary">{reportDialog === 'rename' ? 'Save name' : 'Save report'}</button></div></form></section></div>}
  </div>
}
