import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { BadgeCheck, CircleAlert, Eye, RefreshCw, ShieldCheck, X } from 'lucide-react'
import {
  ApiClientError,
  confirmExpenseAllocation,
  confirmOperatingExpense,
  fetchExpenseAllocations,
  fetchExpensePeriodAllocations,
  fetchExpenseSummary,
  fetchOperatingExpenseById,
  fetchOperatingExpenses,
  fetchSharedExpenseAllocations,
  proposeSharedExpenseAllocation,
  rejectExpenseAllocation,
} from '../api/client'
import type {
  AllocationDriver,
  ExpenseAllocationRecord,
  ExpensePeriodAllocationRecord,
  ExpensePeriodSummary,
  OperatingExpenseRecord,
} from '../api/types'
import { formatAmount } from '../components/MetricCard'
import { useExhibitions } from '../context/ExhibitionContext'

const allocationDrivers: AllocationDriver[] = ['EXHIBITION_AREA', 'ACTUAL_USAGE', 'TIME', 'PARTICIPANTS']

interface AllocationDraftPortion {
  exhibitionId: string
  driverValue: string
}

function displayDate(value: string | null | undefined) {
  if (!value) return 'Not provided'
  const date = new Date(`${value}T12:00:00`)
  return Number.isNaN(date.getTime()) ? 'Not provided' : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date)
}

function expenseStatusLabel(status: string) {
  switch (status) {
    case 'CONFIRMED_ELIGIBLE': return 'Confirmed · eligible'
    case 'PENDING_CONFIRMATION': return 'Pending confirmation'
    case 'PENDING_ALLOCATION': return 'Pending allocation'
    case 'PENDING_CLOSED_PERIOD_REVIEW': return 'Pending closed-period review'
    default: return status.replaceAll('_', ' ').toLowerCase()
  }
}

function allocationStatusLabel(status: string) {
  switch (status) {
    case 'PROPOSED': return 'Proposed'
    case 'PENDING_ALLOCATION': return 'Pending allocation'
    case 'CONFIRMED': return 'Confirmed'
    case 'REJECTED': return 'Rejected'
    default: return status.replaceAll('_', ' ').toLowerCase()
  }
}

function canConfirmExpense(expense: OperatingExpenseRecord) {
  return expense.status === 'PENDING_CONFIRMATION' || expense.status === 'PENDING_CLOSED_PERIOD_REVIEW'
}

export function OperatingExpensesPage() {
  const { exhibitions, selectedExhibition, selectedExhibitionId, reportingPeriod, setReportingPeriod } = useExhibitions()
  const [expenses, setExpenses] = useState<OperatingExpenseRecord[]>([])
  const [expensesLoading, setExpensesLoading] = useState(false)
  const [expensesError, setExpensesError] = useState<string | null>(null)
  const [reloadCounter, setReloadCounter] = useState(0)
  const [sharedAllocations, setSharedAllocations] = useState<ExpenseAllocationRecord[]>([])
  const [allocationSourceExhibitions, setAllocationSourceExhibitions] = useState<Record<number, number | null>>({})
  const [sharedLoading, setSharedLoading] = useState(false)
  const [sharedError, setSharedError] = useState<string | null>(null)
  const { periodStart, periodEnd } = reportingPeriod
  const [summary, setSummary] = useState<ExpensePeriodSummary | null>(null)
  const [summaryLoading, setSummaryLoading] = useState(false)
  const [summaryError, setSummaryError] = useState<string | null>(null)
  const [summaryRequested, setSummaryRequested] = useState(false)
  const [detail, setDetail] = useState<OperatingExpenseRecord | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)
  const [allocationHistory, setAllocationHistory] = useState<ExpenseAllocationRecord[]>([])
  const [periodAllocationHistory, setPeriodAllocationHistory] = useState<ExpensePeriodAllocationRecord[]>([])
  const [historyLoading, setHistoryLoading] = useState(false)
  const [historyError, setHistoryError] = useState<string | null>(null)
  const [evidence, setEvidence] = useState('')
  const [confirmationLoading, setConfirmationLoading] = useState(false)
  const [confirmationError, setConfirmationError] = useState<string | null>(null)
  const [confirmationFieldErrors, setConfirmationFieldErrors] = useState<Record<string, string>>({})
  const [confirmationSuccess, setConfirmationSuccess] = useState<string | null>(null)
  const [driver, setDriver] = useState<AllocationDriver>('ACTUAL_USAGE')
  const [allocationDrafts, setAllocationDrafts] = useState<AllocationDraftPortion[]>([{ exhibitionId: '', driverValue: '' }])
  const [allocationLoading, setAllocationLoading] = useState(false)
  const [allocationError, setAllocationError] = useState<string | null>(null)
  const [allocationFieldErrors, setAllocationFieldErrors] = useState<Record<string, string>>({})
  const [allocationActionLoadingId, setAllocationActionLoadingId] = useState<number | null>(null)

  useEffect(() => {
    if (selectedExhibitionId === null) {
      setExpenses([])
      setExpensesLoading(false)
      return
    }
    const controller = new AbortController()
    setExpensesLoading(true)
    setExpensesError(null)
    void fetchOperatingExpenses(selectedExhibitionId, controller.signal)
      .then(setExpenses)
      .catch((reason: unknown) => { if (!controller.signal.aborted) setExpensesError(reason instanceof ApiClientError ? reason.message : 'Could not load expenses.') })
      .finally(() => { if (!controller.signal.aborted) setExpensesLoading(false) })
    return () => controller.abort()
  }, [selectedExhibitionId, reloadCounter])

  useEffect(() => {
    const sourceExpenseIds = [...new Set(sharedAllocations.map((allocation) => allocation.expenseId))]
    if (sourceExpenseIds.length === 0) {
      setAllocationSourceExhibitions({})
      return
    }
    const controller = new AbortController()
    void Promise.all(sourceExpenseIds.map(async (expenseId) => {
      try {
        const source = await fetchOperatingExpenseById(expenseId, controller.signal)
        return [expenseId, source.exhibitionId] as const
      } catch {
        return [expenseId, null] as const
      }
    })).then((entries) => {
      if (!controller.signal.aborted) setAllocationSourceExhibitions(Object.fromEntries(entries))
    })
    return () => controller.abort()
  }, [sharedAllocations])

  useEffect(() => {
    if (selectedExhibitionId === null) {
      setSharedAllocations([])
      setSharedLoading(false)
      return
    }
    const controller = new AbortController()
    setSharedLoading(true)
    setSharedError(null)
    void fetchSharedExpenseAllocations(selectedExhibitionId, controller.signal)
      .then(setSharedAllocations)
      .catch((reason: unknown) => { if (!controller.signal.aborted) setSharedError(reason instanceof ApiClientError ? reason.message : 'Could not load shared allocation information.') })
      .finally(() => { if (!controller.signal.aborted) setSharedLoading(false) })
    return () => controller.abort()
  }, [selectedExhibitionId, reloadCounter])

  useEffect(() => {
    setSummary(null)
    setSummaryRequested(false)
    setSummaryError(null)
    setDetail(null)
  }, [selectedExhibitionId])

  const reloadData = () => setReloadCounter((current) => current + 1)

  const loadSummary = useCallback(async () => {
    if (selectedExhibitionId === null) return
    setSummaryRequested(true)
    setSummaryLoading(true)
    setSummaryError(null)
    setSummary(null)
    try {
      setSummary(await fetchExpenseSummary(selectedExhibitionId, periodStart, periodEnd))
    } catch (reason) {
      setSummaryError(reason instanceof ApiClientError ? reason.message : 'Could not load the expense summary.')
    } finally {
      setSummaryLoading(false)
    }
  }, [periodEnd, periodStart, selectedExhibitionId])

  useEffect(() => {
    if (selectedExhibitionId !== null && periodStart && periodEnd && periodStart <= periodEnd) void loadSummary()
  }, [loadSummary, periodEnd, periodStart, selectedExhibitionId])

  async function openDetail(expenseId: number) {
    setDetail(null)
    setDetailError(null)
    setHistoryError(null)
    setAllocationHistory([])
    setPeriodAllocationHistory([])
    setEvidence('')
    setConfirmationError(null)
    setConfirmationFieldErrors({})
    setConfirmationSuccess(null)
    setAllocationError(null)
    setAllocationFieldErrors({})
    setAllocationDrafts([{ exhibitionId: '', driverValue: '' }])
    setDetailLoading(true)
    try {
      setDetail(await fetchOperatingExpenseById(expenseId))
    } catch (reason) {
      setDetailError(reason instanceof ApiClientError ? reason.message : 'Could not load this expense.')
    } finally {
      setDetailLoading(false)
    }
  }

  useEffect(() => {
    if (!detail) return
    const controller = new AbortController()
    setHistoryLoading(true)
    setHistoryError(null)
    void Promise.all([
      fetchExpenseAllocations(detail.id, controller.signal),
      fetchExpensePeriodAllocations(detail.id, controller.signal),
    ]).then(([allocations, periodAllocations]) => {
      setAllocationHistory(allocations)
      setPeriodAllocationHistory(periodAllocations)
    }).catch((reason: unknown) => {
      if (!controller.signal.aborted) setHistoryError(reason instanceof ApiClientError ? reason.message : 'Could not load allocation history.')
    }).finally(() => { if (!controller.signal.aborted) setHistoryLoading(false) })
    return () => controller.abort()
  }, [detail?.id])

  async function submitConfirmation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!detail) return
    setConfirmationLoading(true)
    setConfirmationError(null)
    setConfirmationFieldErrors({})
    setConfirmationSuccess(null)
    try {
      const updated = await confirmOperatingExpense(detail.id, evidence)
      setDetail(updated)
      setConfirmationSuccess('Expense confirmed successfully.')
      setEvidence('')
      reloadData()
      if (summaryRequested && periodStart && periodEnd) await loadSummary()
    } catch (reason) {
      if (reason instanceof ApiClientError) {
        setConfirmationError(reason.message)
        setConfirmationFieldErrors(reason.fieldErrors)
      } else setConfirmationError('Could not confirm this expense.')
    } finally {
      setConfirmationLoading(false)
    }
  }

  async function submitAllocationProposal(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!detail) return
    const ids = allocationDrafts.map((portion) => portion.exhibitionId)
    if (ids.some((id) => !id)) {
      setAllocationError('Choose an Exhibition for every allocation portion.')
      return
    }
    if (new Set(ids).size !== ids.length) {
      setAllocationError('Each allocation portion must use a different Exhibition.')
      return
    }
    setAllocationLoading(true)
    setAllocationError(null)
    setAllocationFieldErrors({})
    try {
      await proposeSharedExpenseAllocation(detail.id, driver, allocationDrafts.map((portion) => ({
        exhibitionId: Number(portion.exhibitionId),
        driverValue: portion.driverValue.trim() === '' ? null : Number(portion.driverValue),
      })))
      setAllocationDrafts([{ exhibitionId: '', driverValue: '' }])
      await refreshAllocationHistory(detail.id)
      reloadData()
      if (summaryRequested && periodStart && periodEnd) await loadSummary()
    } catch (reason) {
      if (reason instanceof ApiClientError) {
        setAllocationError(reason.message)
        setAllocationFieldErrors(reason.fieldErrors)
      } else setAllocationError('Could not submit the allocation proposal.')
    } finally {
      setAllocationLoading(false)
    }
  }

  async function refreshAllocationHistory(expenseId: number) {
    try {
      const [allocations, periodAllocations] = await Promise.all([
        fetchExpenseAllocations(expenseId),
        fetchExpensePeriodAllocations(expenseId),
      ])
      setAllocationHistory(allocations)
      setPeriodAllocationHistory(periodAllocations)
    } catch (reason) {
      setHistoryError(reason instanceof ApiClientError ? reason.message : 'Could not refresh allocation history.')
    }
  }

  async function actOnAllocation(allocationId: number, action: 'confirm' | 'reject') {
    if (!detail) return
    setAllocationActionLoadingId(allocationId)
    setHistoryError(null)
    try {
      if (action === 'confirm') await confirmExpenseAllocation(allocationId)
      else await rejectExpenseAllocation(allocationId)
      await refreshAllocationHistory(detail.id)
      reloadData()
      if (summaryRequested && periodStart && periodEnd) await loadSummary()
    } catch (reason) {
      setHistoryError(reason instanceof ApiClientError ? reason.message : 'Could not update this allocation.')
    } finally {
      setAllocationActionLoadingId(null)
    }
  }

  return (
    <div className="expenses-page">
      <section className="welcome-row">
        <div>
          <p className="section-kicker">FINANCIAL OPERATIONS</p>
          <h2>Operating Expenses</h2>
          <p className="welcome-copy">Review imported expenses and their allocation status for {selectedExhibition?.name ?? 'the selected exhibition'}.</p>
        </div>
        {selectedExhibition?.financialDataSynthetic && <span className="synthetic-pill">SYNTHETIC DATA</span>}
      </section>

      {selectedExhibitionId === null && <div className="state-panel" role="status">Select an Exhibition to view Operating Expenses.</div>}

      {selectedExhibitionId !== null && <>
        <section className="expense-summary-panel card-surface">
          <div className="expense-section-heading"><div><h3>Expense summary</h3><p>Choose a reporting period to request confirmed and pending amounts.</p></div><span className="exhibition-code-chip">{selectedExhibition?.code}</span></div>
          <form className="expense-period-form" onSubmit={(event) => { event.preventDefault(); void loadSummary() }}>
              <label>Period start<input type="date" required max={periodEnd || undefined} value={periodStart} onChange={(event) => setReportingPeriod({ ...reportingPeriod, periodStart: event.target.value })} /></label>
              <label>Period end<input type="date" required min={periodStart || undefined} value={periodEnd} onChange={(event) => setReportingPeriod({ ...reportingPeriod, periodEnd: event.target.value })} /></label>
            <button type="submit" className="button button-primary" disabled={summaryLoading || !periodStart || !periodEnd}>Show summary</button>
          </form>
          {summaryLoading && <div className="inline-loading" role="status"><span className="spinner" />Loading summary...</div>}
          {summaryError && <p className="inline-error" role="alert">{summaryError}</p>}
          {!summaryLoading && summary && <>
            <div className="expense-totals">
              <section className="expense-total-card confirmed-total"><span>Confirmed eligible expenses</span><strong>{summary.confirmedExpenses === null ? 'Unavailable' : formatAmount(summary.confirmedExpenses)}</strong></section>
              <section className="expense-total-card pending-total"><span>Pending confirmation</span><strong>{summary.pendingConfirmationExpenses === null ? 'No pending amount' : formatAmount(summary.pendingConfirmationExpenses)}</strong></section>
              <section className="expense-total-card pending-allocation-total"><span>Pending allocation</span><strong>{summary.pendingAllocationExpenses === null ? 'No pending amount' : formatAmount(summary.pendingAllocationExpenses)}</strong></section>
            </div>
            <p className={`summary-completeness${summary.incomplete ? ' is-incomplete' : ''}`} role="status">{summary.incomplete ? 'This period is incomplete; one or more expenses need review, allocation, or cross the period boundary.' : 'Summary returned for the selected period.'}<span>{displayDate(summary.periodStart)} – {displayDate(summary.periodEnd)}</span></p>
          </>}
          {!summaryRequested && <p className="revenue-summary-prompt">Select both dates and request the summary. No period is assumed.</p>}
        </section>

        <section className="expense-records-panel card-surface">
          <div className="expense-section-heading"><div><h3>Expense transactions</h3><p>Imported Operating Expense records for the selected Exhibition.</p></div><button type="button" className="button button-secondary" onClick={reloadData} disabled={expensesLoading}><RefreshCw size={14} /> Refresh</button></div>
          {expensesLoading && <div className="state-panel compact" role="status"><span className="spinner" />Loading expenses...</div>}
          {!expensesLoading && expensesError && <div className="state-panel error-panel" role="alert"><span className="state-icon error-icon"><CircleAlert size={20} /></span><div><strong>Could not load expenses</strong><p>{expensesError}</p></div><button type="button" className="button button-secondary" onClick={reloadData}><RefreshCw size={14} /> Retry</button></div>}
          {!expensesLoading && !expensesError && expenses.length === 0 && <div className="state-panel empty-panel" role="status"><span className="state-icon"><ShieldCheck size={20} /></span><div><strong>No Operating Expenses</strong><p>No imported expenses are available for this Exhibition.</p></div></div>}
          {!expensesLoading && !expensesError && expenses.length > 0 && <div className="expense-table-scroll"><table className="expense-table">
            <thead><tr><th>Transaction</th><th>Category / type</th><th>Service dates</th><th>Supplier</th><th>Amount</th><th>Status / allocation</th><th aria-label="Actions" /></tr></thead>
            <tbody>{expenses.map((expense) => <tr key={expense.id}>
              <td><strong>{expense.transactionId}</strong><small>{expense.description}</small></td>
              <td><strong>{expense.category}</strong><small>{expense.transactionType}</small></td>
              <td>{displayDate(expense.serviceStartDate)}<small>to {displayDate(expense.serviceEndDate)}</small></td>
              <td>{expense.supplier || 'Not provided'}<small>Customer: {expense.customer || 'Not provided'}</small></td>
              <td className="expense-amount">{formatAmount(expense.amount)}{expense.financialDataSynthetic && <small>Synthetic</small>}</td>
              <td><span className={`expense-status expense-status-${expense.status.toLowerCase()}`}>{expenseStatusLabel(expense.status)}</span>{expense.status === 'PENDING_ALLOCATION' && <small className="allocation-incomplete-note">Not included in confirmed OPEX</small>}</td>
              <td><button className="table-action-button" type="button" onClick={() => void openDetail(expense.id)} aria-label={`View ${expense.transactionId}`} title="View details"><Eye size={16} /></button></td>
            </tr>)}</tbody>
          </table></div>}
          <p className="expense-table-note">Confirmed and pending totals are supplied separately by the backend summary. Pending and unallocated amounts are not added to confirmed OPEX.</p>
        </section>

        <section className="shared-expenses-panel card-surface">
          <div className="expense-section-heading"><div><h3>Shared allocations for this Exhibition</h3><p>Latest shared allocation revisions that include this Exhibition.</p></div><span className="exhibition-code-chip">{selectedExhibition?.code}</span></div>
          {sharedLoading && <div className="inline-loading" role="status"><span className="spinner" />Loading shared allocations...</div>}
          {!sharedLoading && sharedError && <p className="inline-error" role="alert">{sharedError}</p>}
          {!sharedLoading && !sharedError && sharedAllocations.length === 0 && <p className="allocation-empty-note">No shared allocation records are available for this Exhibition.</p>}
          {!sharedLoading && !sharedError && sharedAllocations.length > 0 && <div className="expense-table-scroll"><table className="shared-allocation-table">
            <thead><tr><th>Source expense</th><th>Revision</th><th>Driver</th><th>Status</th><th>Allocated amount</th><th /></tr></thead>
              <tbody>{sharedAllocations.map((allocation) => {
              const portion = allocation.portions.find((item) => item.exhibitionId === selectedExhibitionId)
                const sourceExhibitionId = allocationSourceExhibitions[allocation.expenseId]
                const sourceExhibition = exhibitions.find((item) => item.id === sourceExhibitionId)
                const sourceExpenseBelongsElsewhere = sourceExhibitionId !== undefined && sourceExhibitionId !== null && sourceExhibitionId !== selectedExhibitionId
                return <tr key={allocation.id}><td>Expense #{allocation.expenseId}{sourceExpenseBelongsElsewhere && <small className="allocation-incomplete-note">Source: {sourceExhibition?.name ?? `Exhibition #${sourceExhibitionId}`}</small>}</td><td>{allocation.revision}</td><td>{allocation.driver.replaceAll('_', ' ')}</td><td><span className={`expense-status allocation-status-${allocation.status.toLowerCase()}`}>{allocationStatusLabel(allocation.status)}</span></td><td>{portion?.allocatedAmount === null || portion?.allocatedAmount === undefined ? 'Unavailable' : formatAmount(portion.allocatedAmount)}</td><td><button type="button" className="table-action-button" onClick={() => void openDetail(allocation.expenseId)} aria-label={`View source expense ${allocation.expenseId}`}><Eye size={15} /></button></td></tr>
            })}</tbody>
          </table></div>}
        </section>
      </>}

      {(detailLoading || detailError || detail) && <div className="revenue-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setDetail(null) }}>
        <section className="expense-detail-modal" role="dialog" aria-modal="true" aria-labelledby="expense-detail-title">
          <div className="revenue-modal-heading"><div><p className="section-kicker">OPERATING EXPENSE DETAIL</p><h2 id="expense-detail-title">{detail?.transactionId ?? 'Expense record'}</h2></div><button type="button" className="table-action-button" onClick={() => setDetail(null)} aria-label="Close detail"><X size={18} /></button></div>
          {detailLoading && <div className="inline-loading" role="status"><span className="spinner" />Loading expense...</div>}
          {detailError && <p className="inline-error" role="alert">{detailError}</p>}
          {detail && <>
            <dl className="revenue-detail-grid">
              <div><dt>Description</dt><dd>{detail.description}</dd></div><div><dt>Category</dt><dd>{detail.category}</dd></div>
              <div><dt>Transaction type</dt><dd>{detail.transactionType}</dd></div><div><dt>Amount</dt><dd>{formatAmount(detail.amount)}</dd></div>
              <div><dt>Service period</dt><dd>{displayDate(detail.serviceStartDate)} – {displayDate(detail.serviceEndDate)}</dd></div>
              <div><dt>Supplier</dt><dd>{detail.supplier || 'Not provided'}</dd></div><div><dt>Customer</dt><dd>{detail.customer || 'Not provided'}</dd></div>
              <div><dt>Partner</dt><dd>{detail.partner || 'Not provided'}</dd></div><div><dt>Original Transaction ID</dt><dd>{detail.originalTransactionId || 'Not provided'}</dd></div>
              <div><dt>Correction reason</dt><dd>{detail.correctionReason || 'Not provided'}</dd></div><div><dt>Other explanation</dt><dd>{detail.otherExplanation || 'Not provided'}</dd></div>
              <div><dt>Evidence</dt><dd>{detail.evidenceReferenceOrDescription || 'Not provided'}</dd></div>
              <div><dt>Status</dt><dd><span className={`expense-status expense-status-${detail.status.toLowerCase()}`}>{expenseStatusLabel(detail.status)}</span></dd></div>
              <div><dt>Data classification</dt><dd>{detail.financialDataSynthetic ? 'Synthetic financial data' : 'Operational financial data'}</dd></div>
            </dl>

            {canConfirmExpense(detail) && <form className="confirmation-form" onSubmit={(event) => void submitConfirmation(event)}>
              <h3>Confirm Operating Expense</h3><p>Supporting evidence is required before this expense can become confirmed eligible.</p>
              <label htmlFor="expense-confirmation-evidence">Evidence reference or description</label>
              <textarea id="expense-confirmation-evidence" required maxLength={2000} value={evidence} onChange={(event) => setEvidence(event.target.value)} aria-invalid={Boolean(confirmationFieldErrors.evidenceReferenceOrDescription)} />
              {confirmationFieldErrors.evidenceReferenceOrDescription && <span className="field-error">{confirmationFieldErrors.evidenceReferenceOrDescription}</span>}
              {confirmationError && <p className="inline-error" role="alert">{confirmationError}</p>}
              {confirmationSuccess && <p className="inline-success" role="status"><BadgeCheck size={15} />{confirmationSuccess}</p>}
              <button type="submit" className="button button-primary" disabled={confirmationLoading || !evidence.trim()}>{confirmationLoading ? 'Confirming...' : 'Confirm expense'}</button>
            </form>}
            {!canConfirmExpense(detail) && confirmationSuccess && <p className="inline-success" role="status"><BadgeCheck size={15} />{confirmationSuccess}</p>}

            <section className="allocation-history-section">
              <div className="expense-section-heading"><div><h3>Shared allocation history</h3><p>Revision history for this source expense.</p></div></div>
              {historyLoading && <div className="inline-loading" role="status"><span className="spinner" />Loading allocation history...</div>}
              {historyError && <p className="inline-error" role="alert">{historyError}</p>}
              {!historyLoading && !historyError && allocationHistory.length === 0 && <p className="allocation-empty-note">No shared allocation revisions found.</p>}
              {!historyLoading && allocationHistory.map((allocation) => <article className="allocation-revision-card" key={allocation.id}>
                <div className="allocation-revision-heading"><strong>Revision {allocation.revision}</strong><span className={`expense-status allocation-status-${allocation.status.toLowerCase()}`}>{allocationStatusLabel(allocation.status)}</span><small>{allocation.driver.replaceAll('_', ' ')}</small></div>
                <div className="allocation-portion-list">{allocation.portions.map((portion) => <div key={portion.exhibitionId}><span>{portion.exhibitionCode} · driver {portion.driverValue ?? 'Unavailable'}</span><strong>{portion.allocatedAmount === null ? 'Pending amount' : formatAmount(portion.allocatedAmount)}</strong></div>)}</div>
                {allocation.status === 'PROPOSED' && <div className="allocation-actions">
                  <button type="button" className="button button-primary" onClick={() => void actOnAllocation(allocation.id, 'confirm')} disabled={allocationActionLoadingId !== null || detail.status !== 'CONFIRMED_ELIGIBLE'}>{allocationActionLoadingId === allocation.id ? 'Updating...' : 'Confirm allocation'}</button>
                  <button type="button" className="button button-secondary" onClick={() => void actOnAllocation(allocation.id, 'reject')} disabled={allocationActionLoadingId !== null}>{allocationActionLoadingId === allocation.id ? 'Updating...' : 'Reject proposal'}</button>
                  {detail.status !== 'CONFIRMED_ELIGIBLE' && <small>Confirm the source expense before confirming this allocation.</small>}
                </div>}
              </article>)}
            </section>

            <section className="allocation-history-section">
              <div className="expense-section-heading"><div><h3>Period allocation history</h3><p>Read-only history from the existing API.</p></div></div>
              {!historyLoading && !historyError && periodAllocationHistory.length === 0 && <p className="allocation-empty-note">No period allocation revisions found.</p>}
              {!historyLoading && periodAllocationHistory.map((allocation) => <article className="allocation-revision-card" key={allocation.id}>
                <div className="allocation-revision-heading"><strong>Revision {allocation.revision}</strong><span className={`expense-status allocation-status-${allocation.status.toLowerCase()}`}>{allocationStatusLabel(allocation.status)}</span><small>{allocation.calculationBasis}</small></div>
                <div className="allocation-portion-list">{allocation.portions.map((portion, index) => <div key={`${portion.periodStart}-${index}`}><span>{displayDate(portion.periodStart)} – {displayDate(portion.periodEnd)} · actual use {portion.actualUseValue ?? 'Unavailable'}</span><strong>{portion.allocatedAmount === null ? 'Pending amount' : formatAmount(portion.allocatedAmount)}</strong></div>)}</div>
              </article>)}
            </section>

            {!historyLoading && !historyError && periodAllocationHistory.length === 0 && <section className="allocation-history-section">
              <div className="expense-section-heading"><div><h3>Propose shared allocation</h3><p>Enter the API’s driver and per-exhibition driver values. MesseFlow calculates allocated amounts.</p></div></div>
              <form className="shared-allocation-form" onSubmit={(event) => void submitAllocationProposal(event)}>
                <label>Allocation driver<select value={driver} onChange={(event) => setDriver(event.target.value as AllocationDriver)}>{allocationDrivers.map((item) => <option key={item} value={item}>{item.replaceAll('_', ' ')}</option>)}</select></label>
                {allocationDrafts.map((portion, index) => <div className="allocation-input-row" key={index}>
                  <label>Destination Exhibition<select required value={portion.exhibitionId} onChange={(event) => setAllocationDrafts((current) => current.map((item, i) => i === index ? { ...item, exhibitionId: event.target.value } : item))}>
                    <option value="">Select Exhibition</option>{exhibitions.map((exhibition) => <option value={exhibition.id} key={exhibition.id}>{exhibition.name} · {exhibition.code}</option>)}
                  </select></label>
                  <label>Driver value<input type="number" min="0" step="any" value={portion.driverValue} onChange={(event) => setAllocationDrafts((current) => current.map((item, i) => i === index ? { ...item, driverValue: event.target.value } : item))} placeholder="Optional" /></label>
                  {allocationDrafts.length > 1 && <button className="button button-secondary" type="button" onClick={() => setAllocationDrafts((current) => current.filter((_, i) => i !== index))}>Remove</button>}
                </div>)}
                <p className="allocation-form-note">A blank driver value is sent as null; the backend may retain the proposal as pending allocation.</p>
                <div className="allocation-form-actions"><button className="button button-secondary" type="button" onClick={() => setAllocationDrafts((current) => [...current, { exhibitionId: '', driverValue: '' }])}>Add destination</button><button className="button button-primary" type="submit" disabled={allocationLoading}>{allocationLoading ? 'Submitting...' : 'Propose allocation'}</button></div>
                {allocationError && <p className="inline-error" role="alert">{allocationError}</p>}
                {Object.entries(allocationFieldErrors).map(([field, message]) => <p className="field-error" key={field}>{field}: {message}</p>)}
              </form>
            </section>}
          </>}
        </section>
      </div>}
    </div>
  )
}
