import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { BadgeCheck, CircleAlert, Eye, RefreshCw, X } from 'lucide-react'
import { ApiClientError, approveFinancialPlan, fetchFinancialPlanById, fetchFinancialPlans, resolveFinancialPlan } from '../api/client'
import type { FinancialPlanRecord, FinancialPlanResolution } from '../api/types'
import { formatAmount } from '../components/MetricCard'
import { useExhibitions } from '../context/ExhibitionContext'

function displayDate(value: string) {
  const date = new Date(`${value}T12:00:00`)
  return Number.isNaN(date.getTime()) ? 'Not provided' : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date)
}

function planStatusClass(status: string) {
  return status === 'Approved' ? 'financial-plan-status-approved' : 'financial-plan-status-draft'
}

function eligibilityFor(plan: FinancialPlanRecord, resolution: FinancialPlanResolution | null) {
  if (plan.status !== 'Approved') return { label: 'Not eligible · Draft', detail: 'Only Approved plans can be considered for analytics.', tone: 'not-eligible' }
  if (!resolution) return { label: 'Check reporting period', detail: 'Resolve a reporting period to check period matching.', tone: 'unknown' }
  const matching = resolution.matchingApprovedPlans.some((candidate) => candidate.id === plan.id)
  const mismatched = resolution.periodMismatchedApprovedPlans.some((candidate) => candidate.id === plan.id)
  if (resolution.selectedPlan?.id === plan.id) return { label: 'Eligible · selected', detail: 'This Approved plan is selected for the requested analysis period.', tone: 'eligible' }
  if (matching && resolution.resolution === 'AMBIGUOUS') return { label: 'Matching · ambiguous', detail: 'This plan is a matching candidate; explicitly select one candidate to resolve ambiguity.', tone: 'ambiguous' }
  if (matching) return { label: 'Approved match · not selected', detail: 'This plan matches the period but is not selected for this analysis.', tone: 'ambiguous' }
  if (mismatched) return { label: 'Not eligible · period mismatch', detail: 'This Approved plan does not match both reporting period boundaries.', tone: 'not-eligible' }
  return { label: 'Not eligible · no match', detail: 'This plan is not a matching Approved plan for the requested period.', tone: 'not-eligible' }
}

export function FinancialPlansPage() {
  const { selectedExhibition, selectedExhibitionId, reportingPeriod, setReportingPeriod } = useExhibitions()
  const [plans, setPlans] = useState<FinancialPlanRecord[]>([])
  const [plansLoading, setPlansLoading] = useState(false)
  const [plansError, setPlansError] = useState<string | null>(null)
  const [reloadCounter, setReloadCounter] = useState(0)
  const [planDetail, setPlanDetail] = useState<FinancialPlanRecord | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)
  const { periodStart, periodEnd } = reportingPeriod
  const [resolution, setResolution] = useState<FinancialPlanResolution | null>(null)
  const [resolutionLoading, setResolutionLoading] = useState(false)
  const [resolutionError, setResolutionError] = useState<string | null>(null)
  const [resolutionRequested, setResolutionRequested] = useState(false)
  const [candidateSelection, setCandidateSelection] = useState('')
  const [approvalCandidate, setApprovalCandidate] = useState<FinancialPlanRecord | null>(null)
  const [approvalLoading, setApprovalLoading] = useState(false)
  const [approvalError, setApprovalError] = useState<string | null>(null)
  const [approvalSuccess, setApprovalSuccess] = useState<string | null>(null)

  useEffect(() => {
    setPlans([])
    setResolution(null)
    setResolutionRequested(false)
    setCandidateSelection('')
    setPlanDetail(null)
    setApprovalCandidate(null)
    setApprovalSuccess(null)
  }, [selectedExhibitionId])

  useEffect(() => {
    if (selectedExhibitionId === null) {
      setPlans([])
      setPlansLoading(false)
      return
    }
    const controller = new AbortController()
    setPlansLoading(true)
    setPlansError(null)
    void fetchFinancialPlans(selectedExhibitionId, controller.signal)
      .then(setPlans)
      .catch((reason: unknown) => { if (!controller.signal.aborted) setPlansError(reason instanceof ApiClientError ? reason.message : 'Could not load Financial Plans.') })
      .finally(() => { if (!controller.signal.aborted) setPlansLoading(false) })
    return () => controller.abort()
  }, [selectedExhibitionId, reloadCounter])

  const runResolution = useCallback(async (selectedPlanId?: number) => {
    if (selectedExhibitionId === null || !periodStart || !periodEnd || periodStart > periodEnd) return
    setResolutionRequested(true)
    setResolutionLoading(true)
    setResolutionError(null)
    setResolution(null)
    try {
      const result = await resolveFinancialPlan(selectedExhibitionId, periodStart, periodEnd, selectedPlanId)
      setResolution(result)
      setCandidateSelection(result.resolution === 'AMBIGUOUS' ? '' : result.selectedPlan ? String(result.selectedPlan.id) : '')
    } catch (reason) {
      setResolutionError(reason instanceof ApiClientError ? reason.message : 'Could not resolve a plan for this period.')
    } finally {
      setResolutionLoading(false)
    }
  }, [periodEnd, periodStart, selectedExhibitionId])

  useEffect(() => {
    if (selectedExhibitionId !== null && periodStart && periodEnd && periodStart <= periodEnd) void runResolution()
  }, [periodEnd, periodStart, runResolution, selectedExhibitionId])

  async function submitPeriod(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    await runResolution()
  }

  function updatePeriodStart(value: string) {
    setReportingPeriod({ ...reportingPeriod, periodStart: value })
    setResolution(null)
    setResolutionRequested(false)
    setCandidateSelection('')
  }

  function updatePeriodEnd(value: string) {
    setReportingPeriod({ ...reportingPeriod, periodEnd: value })
    setResolution(null)
    setResolutionRequested(false)
    setCandidateSelection('')
  }

  async function openDetail(planId: number) {
    setPlanDetail(null)
    setDetailError(null)
    setDetailLoading(true)
    try {
      setPlanDetail(await fetchFinancialPlanById(planId))
    } catch (reason) {
      setDetailError(reason instanceof ApiClientError ? reason.message : 'Could not load this Financial Plan.')
    } finally {
      setDetailLoading(false)
    }
  }

  async function confirmApproval() {
    if (!approvalCandidate) return
    setApprovalLoading(true)
    setApprovalError(null)
    setApprovalSuccess(null)
    try {
      const approved = await approveFinancialPlan(approvalCandidate.id)
      setApprovalCandidate(null)
      setPlanDetail((current) => current?.id === approved.id ? approved : current)
      setApprovalSuccess(`Plan ${approved.planId} was approved.`)
      setReloadCounter((current) => current + 1)
      if (resolutionRequested && periodStart && periodEnd) await runResolution()
    } catch (reason) {
      setApprovalError(reason instanceof ApiClientError ? reason.message : 'Could not approve this Financial Plan.')
    } finally {
      setApprovalLoading(false)
    }
  }

  const reloadPlans = () => setReloadCounter((current) => current + 1)

  return (
    <div className="financial-plans-page">
      <section className="welcome-row">
        <div><p className="section-kicker">FINANCIAL OPERATIONS</p><h2>Financial Plans</h2><p className="welcome-copy">Review plan assumptions and approval status for {selectedExhibition?.name ?? 'the selected Exhibition'}.</p></div>
        {selectedExhibition?.financialDataSynthetic && <span className="synthetic-pill">SYNTHETIC DATA</span>}
      </section>

      {approvalSuccess && <p className="inline-success plan-success-banner" role="status"><BadgeCheck size={15} />{approvalSuccess}</p>}
      {selectedExhibitionId === null && <div className="state-panel" role="status">Select an Exhibition to view its Financial Plans.</div>}

      {selectedExhibitionId !== null && <>
        <section className="plan-resolution-panel card-surface">
          <div className="plan-section-heading"><div><h3>Analytics plan resolution</h3><p>Check Approved plans against an exact reporting period. A selection applies only to this analysis.</p></div><span className="exhibition-code-chip">{selectedExhibition?.code}</span></div>
          <form className="plan-period-form" onSubmit={(event) => void submitPeriod(event)}>
      <label>Period start<input type="date" required max={periodEnd || undefined} value={periodStart} disabled={resolutionLoading} onChange={(event) => updatePeriodStart(event.target.value)} /></label>
            <label>Period end<input type="date" required min={periodStart || undefined} value={periodEnd} disabled={resolutionLoading} onChange={(event) => updatePeriodEnd(event.target.value)} /></label>
            <button type="submit" className="button button-primary" disabled={resolutionLoading || !periodStart || !periodEnd}>Check matching plans</button>
          </form>
          {resolutionLoading && <div className="inline-loading" role="status"><span className="spinner" />Checking plan matches...</div>}
          {resolutionError && <p className="inline-error" role="alert">{resolutionError}</p>}
          {!resolutionRequested && <p className="plan-resolution-note">Select a reporting period to see matching, mismatched and ambiguous Approved plans.</p>}
          {!resolutionLoading && resolution && <div className={`resolution-result resolution-${resolution.resolution.toLowerCase()}`}>
            <div className="resolution-result-heading"><span className="resolution-state-chip">{resolution.resolution.replaceAll('_', ' ')}</span><strong>{displayDate(resolution.periodStart)} – {displayDate(resolution.periodEnd)}</strong></div>
            {resolution.reason && <p>{resolution.reason}</p>}
            {resolution.selectedPlan && <p className="resolution-selected-plan">Selected plan: <strong>{resolution.selectedPlan.planId}</strong> · {resolution.resolution === 'UNIQUE' ? 'unique matching Approved plan' : 'explicitly selected for this analysis'}</p>}
            {resolution.financialPlanAchievementBlocked && <p className="resolution-blocked-note">Financial Plan Achievement is blocked until an eligible plan is resolved.</p>}
            {resolution.resolution === 'AMBIGUOUS' && <div className="ambiguous-selection">
              <label htmlFor="matching-plan-choice">Matching Approved plans</label>
              <select id="matching-plan-choice" value={candidateSelection} onChange={(event) => setCandidateSelection(event.target.value)}>
                <option value="">Select a plan explicitly</option>
                {resolution.matchingApprovedPlans.map((plan) => <option value={plan.id} key={plan.id}>{plan.planId} · {displayDate(plan.planPeriodStart)} – {displayDate(plan.planPeriodEnd)}</option>)}
              </select>
              <button type="button" className="button button-primary" disabled={!candidateSelection || resolutionLoading} onClick={() => void runResolution(Number(candidateSelection))}>Use selected plan for this analysis</button>
            </div>}
            {resolution.periodMismatchedApprovedPlans.length > 0 && <div className="mismatched-plans"><strong>Approved plans with different period boundaries</strong><span>{resolution.periodMismatchedApprovedPlans.map((plan) => `${plan.planId} (${displayDate(plan.planPeriodStart)} – ${displayDate(plan.planPeriodEnd)})`).join(' · ')}</span></div>}
          </div>}
        </section>

        <section className="financial-plans-list-panel card-surface">
          <div className="plan-section-heading"><div><h3>Plans</h3><p>Plan values and eligibility for analytics.</p></div><button type="button" className="button button-secondary" onClick={reloadPlans} disabled={plansLoading}><RefreshCw size={14} /> Refresh</button></div>
          {plansLoading && <div className="state-panel compact" role="status"><span className="spinner" />Loading Financial Plans...</div>}
          {!plansLoading && plansError && <div className="state-panel error-panel" role="alert"><span className="state-icon error-icon"><CircleAlert size={20} /></span><div><strong>Could not load plans</strong><p>{plansError}</p></div><button type="button" className="button button-secondary" onClick={reloadPlans}><RefreshCw size={14} /> Retry</button></div>}
          {!plansLoading && !plansError && plans.length === 0 && <div className="state-panel empty-panel" role="status"><span className="state-icon"><BadgeCheck size={20} /></span><div><strong>No Financial Plans</strong><p>No plans are available for this Exhibition.</p></div></div>}
          {!plansLoading && !plansError && plans.length > 0 && <div className="financial-plans-table-scroll"><table className="financial-plans-table">
            <thead><tr><th>Plan ID</th><th>Status</th><th>Planned revenue</th><th>Planned expenses</th><th>Planned profit</th><th>Plan period</th><th>Analytics eligibility</th><th /></tr></thead>
            <tbody>{plans.map((plan) => {
              const eligibility = eligibilityFor(plan, resolution)
              return <tr key={plan.id}>
                <td><strong className="plan-id-text">{plan.planId}</strong>{plan.financialDataSynthetic && <small className="plan-synthetic-note">Synthetic plan</small>}</td>
                <td><span className={`financial-plan-status ${planStatusClass(plan.status)}`}>{plan.status}</span></td>
                <td>{formatAmount(plan.plannedRevenue)}</td><td>{formatAmount(plan.plannedOperatingExpenses)}</td><td className="planned-profit-value">{formatAmount(plan.plannedOperatingProfit)}</td>
                <td>{displayDate(plan.planPeriodStart)}<small>to {displayDate(plan.planPeriodEnd)}</small></td>
                <td><span className={`plan-eligibility plan-eligibility-${eligibility.tone}`}>{eligibility.label}</span><small>{eligibility.detail}</small></td>
                <td><div className="plan-row-actions"><button type="button" className="table-action-button" onClick={() => void openDetail(plan.id)} aria-label={`View plan ${plan.planId}`} title="View plan details"><Eye size={16} /></button>{plan.status === 'Draft' && <button type="button" className="button button-secondary plan-approve-button" onClick={() => { setApprovalCandidate(plan); setApprovalError(null) }}>Approve</button>}</div></td>
              </tr>
            })}</tbody>
          </table></div>}
          <p className="plan-table-note">Planned Operating Profit is displayed as returned by the backend. Draft plans do not qualify for plan KPIs.</p>
        </section>
      </>}

      {(detailLoading || detailError || planDetail) && <div className="revenue-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setPlanDetail(null) }}>
        <section className="financial-plan-detail-modal" role="dialog" aria-modal="true" aria-labelledby="plan-detail-title">
          <div className="revenue-modal-heading"><div><p className="section-kicker">FINANCIAL PLAN DETAIL</p><h2 id="plan-detail-title">{planDetail?.planId ?? 'Financial Plan'}</h2></div><button type="button" className="table-action-button" onClick={() => setPlanDetail(null)} aria-label="Close detail"><X size={18} /></button></div>
          {detailLoading && <div className="inline-loading" role="status"><span className="spinner" />Loading plan...</div>}
          {detailError && <p className="inline-error" role="alert">{detailError}</p>}
          {planDetail && <>
            <div className="plan-detail-status-row"><span className={`financial-plan-status ${planStatusClass(planDetail.status)}`}>{planDetail.status}</span>{planDetail.financialDataSynthetic && <span className="synthetic-chip">Synthetic plan</span>}</div>
            <dl className="financial-plan-detail-grid">
              <div><dt>Plan ID</dt><dd>{planDetail.planId}</dd></div><div><dt>Exhibition</dt><dd>{planDetail.exhibitionCode}</dd></div>
              <div><dt>Planned Revenue</dt><dd>{formatAmount(planDetail.plannedRevenue)}</dd></div><div><dt>Planned Operating Expenses</dt><dd>{formatAmount(planDetail.plannedOperatingExpenses)}</dd></div>
              <div><dt>Planned Operating Profit</dt><dd>{formatAmount(planDetail.plannedOperatingProfit)}</dd></div><div><dt>Plan period</dt><dd>{displayDate(planDetail.planPeriodStart)} – {displayDate(planDetail.planPeriodEnd)}</dd></div>
              <div><dt>Created</dt><dd>{new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(planDetail.createdAt))}</dd></div>
              <div><dt>Approved</dt><dd>{planDetail.approvedAt ? new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(planDetail.approvedAt)) : 'Not approved'}</dd></div>
            </dl>
            {planDetail.status === 'Draft' && <button type="button" className="button button-primary" onClick={() => { setApprovalCandidate(planDetail); setApprovalError(null) }}>Approve plan</button>}
          </>}
        </section>
      </div>}

      {approvalCandidate && <div className="approval-modal-backdrop">
        <section className="approval-confirmation-modal" role="alertdialog" aria-modal="true" aria-labelledby="approve-plan-title" aria-describedby="approve-plan-description">
          <div className="revenue-modal-heading"><div><p className="section-kicker">APPROVAL CONFIRMATION</p><h2 id="approve-plan-title">Approve {approvalCandidate.planId}?</h2></div><button type="button" className="table-action-button" onClick={() => setApprovalCandidate(null)} aria-label="Cancel approval" disabled={approvalLoading}><X size={18} /></button></div>
          <p id="approve-plan-description">This will transition this plan from Draft to Approved. Approved plans may be eligible for analytics when their period matches. Confirm the transition?</p>
          {approvalError && <p className="inline-error" role="alert">{approvalError}</p>}
          <div className="approval-modal-actions"><button type="button" className="button button-secondary" onClick={() => setApprovalCandidate(null)} disabled={approvalLoading}>Cancel</button><button type="button" className="button button-primary" onClick={() => void confirmApproval()} disabled={approvalLoading}>{approvalLoading ? 'Approving...' : 'Confirm approval'}</button></div>
        </section>
      </div>}
    </div>
  )
}
