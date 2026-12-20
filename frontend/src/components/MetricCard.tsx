import type { ReactNode } from 'react'
import type { KpiMetric } from '../api/types'

interface MetricCardProps {
  title: string
  icon: ReactNode
  metric?: KpiMetric
  displayValue?: string | null
  unavailableMessage?: string
  note?: string
  accent?: string
  currency?: string
}

export function formatAmount(value: number, currency = 'EUR') {
  return new Intl.NumberFormat('de-DE', { style: 'currency', currency, minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

export function formatCompactCurrency(value: number) {
  return `${new Intl.NumberFormat('de-DE', { notation: 'compact', maximumFractionDigits: 1 }).format(value)} €`
}

export function MetricCard({ title, icon, metric, displayValue, unavailableMessage, note, accent = 'blue', currency }: MetricCardProps) {
  const value = metric?.value
  const renderedValue = displayValue !== undefined ? displayValue : value === null || value === undefined ? null : formatAmount(value, currency)
  const completeness = metric?.completeness

  return (
    <section className={`metric-card accent-${accent}`} aria-label={title}>
      <div className="metric-card-top">
        <span className="metric-icon">{icon}</span>
        {completeness && <span className={`completeness completeness-${completeness.toLowerCase()}`}>{completeness.replaceAll('_', ' ')}</span>}
      </div>
      <p className="metric-title">{title}</p>
      <div className={`metric-value${renderedValue === null ? ' is-unavailable' : ''}`}>
        {renderedValue ?? 'Unavailable'}
      </div>
      {renderedValue === null && <p className="metric-message">{metric?.message ?? unavailableMessage ?? 'There is not enough confirmed data for this period.'}</p>}
      {renderedValue !== null && note && <p className="metric-message">{note}</p>}
      {metric?.pendingConfirmationValue !== null && metric?.pendingConfirmationValue !== undefined && (
        <div className="pending-line"><span>Pending confirmation</span><strong>{formatAmount(metric.pendingConfirmationValue, currency)}</strong></div>
      )}
      {metric?.pendingAllocationValue !== null && metric?.pendingAllocationValue !== undefined && (
        <div className="pending-line"><span>Pending allocation</span><strong>{formatAmount(metric.pendingAllocationValue, currency)}</strong></div>
      )}
    </section>
  )
}
