import { useCallback, useEffect, useState } from 'react'
import { BadgeCheck, CircleAlert, Eye, RefreshCw, ShieldCheck, X } from 'lucide-react'
import { ApiClientError, confirmRevenue, fetchRevenue, fetchRevenueById, fetchRevenueSummary } from '../api/client'
import type { RevenuePeriodSummary, RevenueRecord } from '../api/types'
import { formatAmount } from '../components/MetricCard'
import { useExhibitions } from '../context/ExhibitionContext'

function displayDate(value: string | null | undefined) {
  if (!value) return 'Not provided'
  const date = new Date(`${value}T12:00:00`)
  return Number.isNaN(date.getTime()) ? 'Not provided' : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date)
}

function statusLabel(status: string) {
  switch (status) {
    case 'CONFIRMED_ELIGIBLE': return 'Confirmed · eligible'
    case 'PENDING_CONFIRMATION': return 'Pending confirmation'
    case 'PENDING_CLOSED_PERIOD_REVIEW': return 'Pending closed-period review'
    default: return status.replaceAll('_', ' ').toLowerCase()
  }
}

function recordCanBeConfirmed(record: RevenueRecord) {
  return record.status === 'PENDING_CONFIRMATION'
    || (record.status === 'PENDING_CLOSED_PERIOD_REVIEW'
      && (record.transactionType === 'Refund' || record.transactionType === 'Correction'))
}

function isClosedPeriodAdjustment(record: RevenueRecord) {
  return record.status === 'PENDING_CLOSED_PERIOD_REVIEW'
    && (record.transactionType === 'Refund' || record.transactionType === 'Correction')
}

export function RevenuePage() {
  const { selectedExhibition, selectedExhibitionId, reportingPeriod, setReportingPeriod } = useExhibitions()
  const [records, setRecords] = useState<RevenueRecord[]>([])
  const [recordsLoading, setRecordsLoading] = useState(false)
  const [recordsError, setRecordsError] = useState<string | null>(null)
  const [reloadCounter, setReloadCounter] = useState(0)
  const { periodStart, periodEnd } = reportingPeriod
  const [summary, setSummary] = useState<RevenuePeriodSummary | null>(null)
  const [summaryLoading, setSummaryLoading] = useState(false)
  const [summaryError, setSummaryError] = useState<string | null>(null)
  const [summaryRequested, setSummaryRequested] = useState(false)
  const [detail, setDetail] = useState<RevenueRecord | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)
  const [confirmationEvidence, setConfirmationEvidence] = useState('')
  const [confirmationLoading, setConfirmationLoading] = useState(false)
  const [confirmationError, setConfirmationError] = useState<string | null>(null)
  const [confirmationFieldErrors, setConfirmationFieldErrors] = useState<Record<string, string>>({})
  const [confirmationSuccess, setConfirmationSuccess] = useState<string | null>(null)

  useEffect(() => {
    if (selectedExhibitionId === null) {
      setRecords([])
      setRecordsLoading(false)
      return
    }
    const controller = new AbortController()
    setRecordsLoading(true)
    setRecordsError(null)
    void fetchRevenue(selectedExhibitionId, controller.signal)
      .then(setRecords)
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) setRecordsError(reason instanceof ApiClientError ? reason.message : 'Could not load Revenue records.')
      })
      .finally(() => { if (!controller.signal.aborted) setRecordsLoading(false) })
    return () => controller.abort()
  }, [selectedExhibitionId, reloadCounter])

  useEffect(() => {
    setSummary(null)
    setSummaryRequested(false)
    setSummaryError(null)
    setDetail(null)
    setConfirmationError(null)
    setConfirmationFieldErrors({})
    setConfirmationSuccess(null)
  }, [selectedExhibitionId])

  const loadSummary = useCallback(async () => {
    if (selectedExhibitionId === null) return
    setSummaryRequested(true)
    setSummaryLoading(true)
    setSummaryError(null)
    setSummary(null)
    try {
      const result = await fetchRevenueSummary(selectedExhibitionId, periodStart, periodEnd)
      setSummary(result)
    } catch (reason) {
      setSummaryError(reason instanceof ApiClientError ? reason.message : 'Could not load the Revenue summary.')
    } finally {
      setSummaryLoading(false)
    }
  }, [periodEnd, periodStart, selectedExhibitionId])

  useEffect(() => {
    if (selectedExhibitionId !== null && periodStart && periodEnd && periodStart <= periodEnd) void loadSummary()
  }, [loadSummary, periodEnd, periodStart, selectedExhibitionId])

  async function openDetail(revenueId: number) {
    setDetail(null)
    setDetailError(null)
    setDetailLoading(true)
    setConfirmationEvidence('')
    setConfirmationError(null)
    setConfirmationFieldErrors({})
    setConfirmationSuccess(null)
    try {
      setDetail(await fetchRevenueById(revenueId))
    } catch (reason) {
      setDetailError(reason instanceof ApiClientError ? reason.message : 'Could not load this Revenue record.')
    } finally {
      setDetailLoading(false)
    }
  }

  async function submitConfirmation(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!detail) return
    setConfirmationLoading(true)
    setConfirmationError(null)
    setConfirmationFieldErrors({})
    setConfirmationSuccess(null)
    try {
      const updated = await confirmRevenue(detail.id, confirmationEvidence, isClosedPeriodAdjustment(detail))
      setDetail(updated)
      setConfirmationSuccess('Revenue record confirmed successfully.')
      setConfirmationEvidence('')
      setReloadCounter((current) => current + 1)
      if (summaryRequested && periodStart && periodEnd) await loadSummary()
    } catch (reason) {
      if (reason instanceof ApiClientError) {
        setConfirmationError(reason.message)
        setConfirmationFieldErrors(reason.fieldErrors)
      } else {
        setConfirmationError('Could not confirm this Revenue record.')
      }
    } finally {
      setConfirmationLoading(false)
    }
  }

  const reloadRecords = () => setReloadCounter((current) => current + 1)

  return (
    <div className="revenue-page">
      <section className="welcome-row">
        <div>
          <p className="section-kicker">FINANCIAL OPERATIONS</p>
          <h2>Revenue</h2>
          <p className="welcome-copy">Review imported revenue and confirm eligible transactions for {selectedExhibition?.name ?? 'the selected exhibition'}.</p>
        </div>
        {selectedExhibition?.financialDataSynthetic && <span className="synthetic-pill">SYNTHETIC DATA</span>}
      </section>

      {selectedExhibitionId === null && <div className="state-panel" role="status">Select an exhibition to view its Revenue records.</div>}

      {selectedExhibitionId !== null && (
        <>
          <section className="revenue-summary-panel card-surface">
            <div className="revenue-section-heading">
              <div><h3>Revenue summary</h3><p>Choose a reporting period to request confirmed and pending totals.</p></div>
              <span className="exhibition-code-chip">{selectedExhibition?.code}</span>
            </div>
            <form className="revenue-period-form" onSubmit={(event) => { event.preventDefault(); void loadSummary() }}>
              <label>Period start<input type="date" required max={periodEnd || undefined} value={periodStart} onChange={(event) => setReportingPeriod({ ...reportingPeriod, periodStart: event.target.value })} /></label>
              <label>Period end<input type="date" required min={periodStart || undefined} value={periodEnd} onChange={(event) => setReportingPeriod({ ...reportingPeriod, periodEnd: event.target.value })} /></label>
              <button type="submit" className="button button-primary" disabled={summaryLoading || !periodStart || !periodEnd}>Show summary</button>
            </form>
            {summaryLoading && <div className="inline-loading" role="status"><span className="spinner" />Loading summary...</div>}
            {summaryError && <p className="inline-error" role="alert">{summaryError}</p>}
            {!summaryLoading && summary && (
              <>
                <div className="revenue-totals">
                  <section className="revenue-total-card confirmed-total"><span>Confirmed eligible revenue</span><strong>{summary.confirmedRevenue === null ? 'Unavailable' : formatAmount(summary.confirmedRevenue)}</strong></section>
                  <section className="revenue-total-card pending-total"><span>Pending revenue (excluded from confirmed)</span><strong>{summary.pendingRevenue === null ? 'Unavailable' : formatAmount(summary.pendingRevenue)}</strong></section>
                </div>
                <p className={`summary-completeness${summary.incomplete ? ' is-incomplete' : ''}`} role="status">
                  {summary.incomplete ? 'This period is incomplete; one or more records need review or cross the period boundary.' : 'Summary returned for the selected period.'}
                  <span>{displayDate(summary.periodStart)} – {displayDate(summary.periodEnd)}</span>
                </p>
              </>
            )}
            {!summaryRequested && <p className="revenue-summary-prompt">Select both dates and request the summary. No period is assumed.</p>}
          </section>

          <section className="revenue-records-panel card-surface">
            <div className="revenue-section-heading">
              <div><h3>Transactions</h3><p>Imported records for the selected exhibition.</p></div>
              <button type="button" className="button button-secondary" onClick={reloadRecords} disabled={recordsLoading}><RefreshCw size={14} /> Refresh</button>
            </div>

            {recordsLoading && <div className="state-panel compact" role="status"><span className="spinner" />Loading Revenue records...</div>}
            {!recordsLoading && recordsError && (
              <div className="state-panel error-panel" role="alert"><span className="state-icon error-icon"><CircleAlert size={20} /></span><div><strong>Could not load Revenue</strong><p>{recordsError}</p></div><button type="button" className="button button-secondary" onClick={reloadRecords}><RefreshCw size={14} /> Retry</button></div>
            )}
            {!recordsLoading && !recordsError && records.length === 0 && (
              <div className="state-panel empty-panel" role="status"><span className="state-icon"><ShieldCheck size={20} /></span><div><strong>No Revenue records</strong><p>No imported Revenue records are available for this exhibition.</p></div></div>
            )}
            {!recordsLoading && !recordsError && records.length > 0 && (
              <div className="revenue-table-scroll"><table className="revenue-table">
                <thead><tr><th>Transaction</th><th>Type</th><th>Service dates</th><th>Customer / partner</th><th>Amount</th><th>Status</th><th aria-label="Actions" /></tr></thead>
                <tbody>{records.map((record) => (
                  <tr key={record.id}>
                    <td><strong>{record.transactionId}</strong><small>{record.description}</small></td>
                    <td><span className="transaction-type-chip">{record.transactionType}</span><small>{record.category}</small></td>
                    <td>{displayDate(record.serviceStartDate)}<small>to {displayDate(record.serviceEndDate)}</small></td>
                    <td>{record.customer || 'Not provided'}<small>Partner: {record.partner || 'Not provided'}</small></td>
                    <td className="revenue-amount">{formatAmount(record.amount)}{record.financialDataSynthetic && <small>Synthetic</small>}</td>
                    <td><span className={`revenue-status status-${record.status.toLowerCase()}`}>{statusLabel(record.status)}</span></td>
                    <td><button className="table-action-button" type="button" onClick={() => void openDetail(record.id)} aria-label={`View ${record.transactionId}`} title="View details"><Eye size={16} /></button></td>
                  </tr>
                ))}</tbody>
              </table></div>
            )}
            <p className="revenue-table-note">Only amounts reported in the backend confirmed summary are included in confirmed totals. Pending amounts remain separate.</p>
          </section>
        </>
      )}

      {(detailLoading || detailError || detail) && (
        <div className="revenue-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setDetail(null) }}>
          <section className="revenue-detail-modal" role="dialog" aria-modal="true" aria-labelledby="revenue-detail-title">
            <div className="revenue-modal-heading"><div><p className="section-kicker">TRANSACTION DETAIL</p><h2 id="revenue-detail-title">{detail?.transactionId ?? 'Revenue record'}</h2></div><button type="button" className="table-action-button" onClick={() => setDetail(null)} aria-label="Close detail"><X size={18} /></button></div>
            {detailLoading && <div className="inline-loading" role="status"><span className="spinner" />Loading transaction...</div>}
            {detailError && <p className="inline-error" role="alert">{detailError}</p>}
            {detail && <>
              <dl className="revenue-detail-grid">
                <div><dt>Description</dt><dd>{detail.description}</dd></div>
                <div><dt>Category</dt><dd>{detail.category}</dd></div>
                <div><dt>Transaction type</dt><dd>{detail.transactionType}</dd></div>
                <div><dt>Amount</dt><dd>{formatAmount(detail.amount)}</dd></div>
                <div><dt>Service period</dt><dd>{displayDate(detail.serviceStartDate)} – {displayDate(detail.serviceEndDate)}</dd></div>
                <div><dt>Customer</dt><dd>{detail.customer || 'Not provided'}</dd></div>
                <div><dt>Partner</dt><dd>{detail.partner || 'Not provided'}</dd></div>
                <div><dt>Supplier</dt><dd>{detail.supplier || 'Not provided'}</dd></div>
                <div><dt>Original Transaction ID</dt><dd>{detail.originalTransactionId || 'Not provided'}</dd></div>
                <div><dt>Correction reason</dt><dd>{detail.correctionReason || 'Not provided'}</dd></div>
                <div><dt>Other explanation</dt><dd>{detail.otherExplanation || 'Not provided'}</dd></div>
                <div><dt>Evidence</dt><dd>{detail.evidenceReferenceOrDescription || 'Not provided'}</dd></div>
                <div><dt>Status</dt><dd><span className={`revenue-status status-${detail.status.toLowerCase()}`}>{statusLabel(detail.status)}</span></dd></div>
                <div><dt>Data classification</dt><dd>{detail.financialDataSynthetic ? 'Synthetic financial data' : 'Operational financial data'}</dd></div>
              </dl>
              {recordCanBeConfirmed(detail) && <form className="confirmation-form" onSubmit={(event) => void submitConfirmation(event)}>
                <h3>Confirm Revenue</h3>
                <p>Provide a supporting evidence reference or description. Confirmation changes the record to confirmed eligible.</p>
                <label htmlFor="revenue-confirmation-evidence">Evidence reference or description</label>
                <textarea id="revenue-confirmation-evidence" required maxLength={2000} value={confirmationEvidence} onChange={(event) => setConfirmationEvidence(event.target.value)} aria-invalid={Boolean(confirmationFieldErrors.evidenceReferenceOrDescription)} />
                {confirmationFieldErrors.evidenceReferenceOrDescription && <span className="field-error">{confirmationFieldErrors.evidenceReferenceOrDescription}</span>}
                {confirmationError && <p className="inline-error" role="alert">{confirmationError}</p>}
                {confirmationSuccess && <p className="inline-success" role="status"><BadgeCheck size={15} />{confirmationSuccess}</p>}
                <button type="submit" className="button button-primary" disabled={confirmationLoading || !confirmationEvidence.trim()}>{confirmationLoading ? 'Confirming...' : 'Confirm record'}</button>
              </form>}
              {!recordCanBeConfirmed(detail) && confirmationSuccess && <p className="inline-success" role="status"><BadgeCheck size={15} />{confirmationSuccess}</p>}
            </>}
          </section>
        </div>
      )}
    </div>
  )
}
