import { lazy, Suspense, useEffect, useMemo, useState } from 'react'
import { Activity, ArrowDownRight, ArrowUpRight, BadgeCheck, BarChart3, Building2, CircleAlert, Coins, RefreshCw, Wallet } from 'lucide-react'
import { ApiClientError, fetchAnalytics } from '../api/client'
import type { FinancialAnalytics } from '../api/types'
import { MetricCard, formatAmount } from '../components/MetricCard'
import { useExhibitions } from '../context/ExhibitionContext'
import { ANALYTICS_CONFIGURATION_CHANGED_EVENT, readLastAnalyticsConfiguration } from '../utils/analyticsStorage'
import type { AnalyticsConfiguration } from '../utils/analyticsStorage'

const ConfirmedComparisonChart = lazy(() => import('../components/ConfirmedComparisonChart').then((module) => ({ default: module.ConfirmedComparisonChart })))

function displayDate(date: string) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(`${date}T12:00:00`))
}

function completenessLabel(value: string) {
  if (value === 'COMPLETE') return 'Complete'
  if (value === 'INCOMPLETE') return 'Incomplete'
  return 'Insufficient data'
}

export function DashboardPage() {
  const { exhibitions, selectedExhibition, selectedExhibitionId, reportingPeriod, loading: catalogueLoading, error: catalogueError, reload } = useExhibitions()
  const [analytics, setAnalytics] = useState<FinancialAnalytics | null>(null)
  const [analyticsLoading, setAnalyticsLoading] = useState(false)
  const [analyticsError, setAnalyticsError] = useState<string | null>(null)
  const [planSelection, setPlanSelection] = useState<{ exhibitionId: number; planId: number } | null>(null)
  const [analyticsRetry, setAnalyticsRetry] = useState(0)
  const [sharedConfiguration, setSharedConfiguration] = useState<AnalyticsConfiguration | null>(() => readLastAnalyticsConfiguration().value)
  useEffect(() => {
    const refreshConfiguration = () => setSharedConfiguration(readLastAnalyticsConfiguration().value)
    window.addEventListener(ANALYTICS_CONFIGURATION_CHANGED_EVENT, refreshConfiguration)
    window.addEventListener('storage', refreshConfiguration)
    return () => {
      window.removeEventListener(ANALYTICS_CONFIGURATION_CHANGED_EVENT, refreshConfiguration)
      window.removeEventListener('storage', refreshConfiguration)
    }
  }, [])

  const selectedPlanId = planSelection?.exhibitionId === selectedExhibitionId
    ? planSelection.planId
    : sharedConfiguration?.exhibitionId === selectedExhibitionId
      ? sharedConfiguration.selectedPlanId ?? undefined
      : undefined
  const analyticsPeriod = { ...reportingPeriod, periodType: sharedConfiguration?.periodType ?? 'MONTH' }

  useEffect(() => {
    if (selectedExhibitionId === null) {
      setAnalytics(null)
      return
    }
    const controller = new AbortController()
    setAnalyticsLoading(true)
    setAnalyticsError(null)
    void fetchAnalytics(selectedExhibitionId, selectedPlanId, controller.signal, analyticsPeriod)
      .then(setAnalytics)
      .catch((reason: unknown) => {
        if (controller.signal.aborted) return
        setAnalyticsError(reason instanceof ApiClientError ? reason.message : 'Could not load analytics for this exhibition.')
        setAnalytics(null)
      })
      .finally(() => {
        if (!controller.signal.aborted) setAnalyticsLoading(false)
      })
    return () => controller.abort()
  }, [selectedExhibitionId, selectedPlanId, analyticsPeriod.periodStart, analyticsPeriod.periodEnd, analyticsPeriod.periodType, analyticsRetry])

  const chartData = useMemo(() => {
    if (!analytics || analytics.revenue.value === null || analytics.operatingExpenses.value === null
      || analytics.revenue.completeness !== 'COMPLETE' || analytics.operatingExpenses.completeness !== 'COMPLETE') return null
    return [
      { name: 'Revenue', amount: analytics.revenue.value },
      { name: 'Operating expenses', amount: analytics.operatingExpenses.value },
    ]
  }, [analytics])

  const retryAnalytics = () => setAnalyticsRetry((retry) => retry + 1)

  const achievement = analytics?.financialPlanAchievement
  const achievementDisplay = achievement?.status === 'PERCENTAGE' && achievement.percentage !== null
    ? `${new Intl.NumberFormat('de-DE', { maximumFractionDigits: 2 }).format(achievement.percentage)}%`
    : achievement?.status === 'ABSOLUTE_VARIANCE' && achievement.absoluteVariance !== null
      ? formatAmount(achievement.absoluteVariance)
      : null

  return (
    <div className="dashboard-page">
      <section className="welcome-row">
        <div>
          <p className="section-kicker">OVERVIEW</p>
          <h2>Financial overview</h2>
          <p className="welcome-copy">A clear view of confirmed performance and the data that still needs attention.</p>
        </div>
        <div className="period-control">
          <span className="period-icon"><Activity size={16} /></span>
          <span>{analytics ? `${displayDate(analytics.periodStart)} — ${displayDate(analytics.periodEnd)}` : `${displayDate(reportingPeriod.periodStart)} — ${displayDate(reportingPeriod.periodEnd)}`}</span>
          <span className="period-label">REPORTING PERIOD</span>
        </div>
      </section>

      {catalogueLoading && <div className="state-panel" role="status"><span className="spinner" />Loading exhibition catalogue…</div>}

      {!catalogueLoading && catalogueError && (
        <div className="state-panel error-panel" role="alert">
          <span className="state-icon error-icon"><CircleAlert size={20} /></span>
          <div><strong>Could not load exhibitions</strong><p>{catalogueError}</p></div>
          <button type="button" className="button button-secondary" onClick={() => void reload()}><RefreshCw size={15} /> Retry</button>
        </div>
      )}

      {!catalogueLoading && !catalogueError && exhibitions.length === 0 && (
        <div className="state-panel empty-panel" role="status">
          <span className="state-icon"><Building2 size={20} /></span>
          <div><strong>No exhibitions in the catalogue</strong><p>The dashboard will show financial information when a supported exhibition is available.</p></div>
          <button type="button" className="button button-secondary" onClick={() => void reload()}><RefreshCw size={15} /> Refresh</button>
        </div>
      )}

      {!catalogueLoading && !catalogueError && exhibitions.length > 0 && (
        <>
          <section className="dashboard-summary-row">
            <div className="catalogue-summary card-surface">
              <div className="summary-icon"><Building2 size={19} /></div>
              <div><span className="summary-label">SUPPORTED EXHIBITIONS</span><strong>{exhibitions.length}</strong><span className="summary-foot">Available in the catalogue</span></div>
            </div>
            <div className="selected-exhibition-card card-surface">
              <div className="selected-exhibition-heading">
                <div className="summary-icon green"><BadgeCheck size={19} /></div>
                <div><span className="summary-label">CURRENT EXHIBITION</span><strong>{selectedExhibition?.name ?? 'Select an exhibition'}</strong></div>
              </div>
              {selectedExhibition && <div className="exhibition-meta"><span className="code-chip">{selectedExhibition.code}</span>{selectedExhibition.demoExhibition && <span className="demo-chip">Demo exhibition</span>}{selectedExhibition.financialDataSynthetic && <span className="synthetic-chip">Synthetic financial data</span>}</div>}
            </div>
          </section>

          <section className="section-heading-row">
            <div><h3>Key performance indicators</h3><p>Confirmed values for the selected exhibition and reporting period.</p></div>
            {analytics && <span className="period-type-chip">{analytics.periodType.replaceAll('_', ' ')}</span>}
          </section>

          {analyticsLoading && <div className="state-panel compact" role="status"><span className="spinner" />Loading financial analytics…</div>}
          {!analyticsLoading && analyticsError && (
            <div className="state-panel error-panel compact" role="alert">
              <span className="state-icon error-icon"><CircleAlert size={20} /></span><div><strong>Analytics unavailable</strong><p>{analyticsError}</p></div>
              <button type="button" className="button button-secondary" onClick={retryAnalytics}><RefreshCw size={15} /> Retry</button>
            </div>
          )}

          {!analyticsLoading && !analyticsError && analytics && (
            <>
              {analytics.financialDataSynthetic && <div className="synthetic-banner"><span className="synthetic-dot" /><span><strong>Synthetic demo data</strong> — financial records for this exhibition are marked as synthetic.</span></div>}
              <div className="metrics-grid">
                <MetricCard title="Revenue" icon={<ArrowUpRight size={18} />} metric={analytics.revenue} accent="teal" />
                <MetricCard title="Operating expenses" icon={<ArrowDownRight size={18} />} metric={analytics.operatingExpenses} accent="amber" />
                <MetricCard title="Operating profit" icon={<Wallet size={18} />} metric={analytics.operatingProfit} accent="navy" />
                <MetricCard
                  title="Financial plan achievement"
                  icon={<Coins size={18} />}
                  displayValue={achievementDisplay}
                  unavailableMessage={achievement?.message ?? 'No eligible Financial Plan achievement is available for this period.'}
                  note={achievement?.status === 'ABSOLUTE_VARIANCE' ? 'Absolute variance; percentage is not available.' : undefined}
                  accent="violet"
                />
              </div>

              {achievement?.status === 'AMBIGUOUS' && achievement.candidatePlans.length > 1 && (
                <div className="plan-selection card-surface">
                  <div><strong>Choose a Financial Plan</strong><p>Several approved plans match this period. Select one to calculate achievement.</p></div>
                  <label><span className="sr-only">Matching plan</span>
                    <select value={selectedPlanId ?? ''} onChange={(event) => {
                      if (event.target.value && selectedExhibitionId !== null) setPlanSelection({ exhibitionId: selectedExhibitionId, planId: Number(event.target.value) })
                      else setPlanSelection(null)
                    }}>
                      <option value="">Select a plan...</option>
                      {achievement.candidatePlans.map((plan) => <option key={plan.id} value={plan.id}>{plan.planId}</option>)}
                    </select>
                  </label>
                </div>
              )}

              <div className="dashboard-content-grid">
                <section className="chart-card card-surface">
                  <div className="card-heading"><div><h3>Confirmed revenue and expenses</h3><p>Period totals from the selected exhibition</p></div><span className="card-heading-icon"><BarChart3 size={18} /></span></div>
                  {chartData ? (
                    <Suspense fallback={<div className="chart-wrap chart-loading">Loading chart...</div>}>
                      <ConfirmedComparisonChart data={chartData} />
                    </Suspense>
                  ) : (
                    <div className="chart-unavailable"><span><BarChart3 size={22} /></span><strong>Chart unavailable</strong><p>Complete confirmed Revenue and Operating Expense data is needed to compare period totals.</p></div>
                  )}
                  <div className="chart-legend"><span><i className="legend-dot revenue-dot" />Revenue</span><span><i className="legend-dot expense-dot" />Operating expenses</span></div>
                </section>

                <section className="data-status-card card-surface">
                  <div className="card-heading"><div><h3>Data status</h3><p>Completeness for this reporting period</p></div><span className="card-heading-icon status-heading-icon"><Activity size={18} /></span></div>
                  <div className="data-status-list">
                    {[
                      { label: 'Revenue', value: analytics.revenue.completeness },
                      { label: 'Operating expenses', value: analytics.operatingExpenses.completeness },
                      { label: 'Operating profit', value: analytics.operatingProfit.completeness },
                    ].map((item) => <div className="data-status-row" key={item.label}><span>{item.label}</span><span className={`status-label status-${item.value.toLowerCase()}`}><i />{completenessLabel(item.value)}</span></div>)}
                  </div>
                  {analytics.warnings.length > 0 ? <div className="warnings-box"><strong>Analytics notes</strong>{analytics.warnings.map((warning) => <p key={warning}>{warning}</p>)}</div> : <p className="data-status-note">Pending amounts remain separate from confirmed totals.</p>}
                </section>
              </div>

              <section className="exhibition-table-card card-surface">
                <div className="card-heading"><div><h3>Exhibition catalogue</h3><p>Supported exhibitions available to this workspace</p></div><span className="table-count">{exhibitions.length} total</span></div>
                <div className="table-scroll"><table>
                  <thead><tr><th>Exhibition</th><th>Code</th><th>Catalogue type</th><th>Financial data</th></tr></thead>
                  <tbody>{exhibitions.map((exhibition) => <tr key={exhibition.id} className={exhibition.id === selectedExhibitionId ? 'selected-row' : ''}>
                    <td><span className="table-exhibition-name"><span className="table-building-icon"><Building2 size={16} /></span>{exhibition.name}{exhibition.id === selectedExhibitionId && <span className="current-tag">Selected</span>}</span></td>
                    <td><span className="code-chip">{exhibition.code}</span></td>
                    <td>{exhibition.demoExhibition ? <span className="demo-chip">Demo</span> : <span className="standard-chip">Catalogue</span>}</td>
                    <td>{exhibition.financialDataSynthetic ? <span className="synthetic-chip">Synthetic</span> : <span className="standard-chip">Operational</span>}</td>
                  </tr>)}</tbody>
                </table></div>
              </section>
              <p className="data-source-note">Dashboard values come from the backend analytics API. Amounts are shown as returned by the API.</p>
            </>
          )}
        </>
      )}
    </div>
  )
}
