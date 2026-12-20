import { useCallback, useEffect, useMemo, useState } from 'react'
import { AlertCircle, CheckCircle2, FileSpreadsheet, RefreshCw, Upload, X } from 'lucide-react'
import { Link } from 'react-router-dom'
import {
  ApiClientError,
  cancelImportBatch,
  confirmImportBatch,
  correctImportRow,
  excludeImportRow,
  fetchExhibitions,
  fetchImportBatch,
  fetchImportPreview,
  uploadImportWorkbook,
} from '../api/client'
import type { ImportBatch, ImportRow, ImportRowStatus, ImportRowType } from '../api/types'
import { formatAmount } from '../components/MetricCard'
import { useExhibitions } from '../context/ExhibitionContext'

const HISTORY_KEY = 'messeflow.import.batchIds'
const CORRECTABLE_FIELDS = ['Description', 'Category', 'Amount', 'Service Start Date', 'Service End Date', 'Customer', 'Partner', 'Supplier', 'Correction Reason'] as const
const GROUPS: Array<{ type: ImportRowType; title: string }> = [
  { type: 'REVENUE', title: 'Revenue' },
  { type: 'OPERATING_EXPENSE', title: 'Operating Expenses' },
  { type: 'FINANCIAL_PLAN', title: 'Financial Plans' },
]

function messageOf(reason: unknown) {
  return reason instanceof ApiClientError ? reason.message : 'The request could not be completed.'
}

function statusLabel(status: string) { return status.replaceAll('_', ' ') }

const MONEY_FIELDS = new Set(['Amount', 'Planned Revenue', 'Planned Operating Expenses'])

function displayValue(field: string, value: unknown) {
  if (value === null || value === undefined || value === '') return '—'
  if (MONEY_FIELDS.has(field)) {
    const amount = typeof value === 'number' ? value : typeof value === 'string' && value.trim() !== '' ? Number(value) : Number.NaN
    if (Number.isFinite(amount)) return formatAmount(amount)
  }
  if (typeof value === 'object') return JSON.stringify(value)
  return String(value)
}

function dateInputValue(value: unknown) {
  if (typeof value !== 'string') return ''
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return value
  const match = /^(\d{2})\.(\d{2})\.(\d{4})$/.exec(value)
  return match ? `${match[3]}-${match[2]}-${match[1]}` : ''
}

function readBatchIds(): number[] {
  try {
    const raw = sessionStorage.getItem(HISTORY_KEY)
    const parsed: unknown = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed.filter((id): id is number => Number.isInteger(id) && id > 0).slice(0, 8) : []
  } catch { return [] }
}

function rememberBatchId(id: number) {
  try { sessionStorage.setItem(HISTORY_KEY, JSON.stringify([id, ...readBatchIds().filter((oldId) => oldId !== id)].slice(0, 8))) } catch { /* browser storage may be unavailable */ }
}

function StatusBadge({ status }: { status: ImportRowStatus | string }) {
  return <span className={`import-status import-status-${status.toLowerCase()}`}>{statusLabel(status)}</span>
}

export function ExcelImportPage() {
  const { exhibitions, setSelectedExhibitionId, reload: reloadExhibitions } = useExhibitions()
  const [batch, setBatch] = useState<ImportBatch | null>(null)
  const [rows, setRows] = useState<ImportRow[]>([])
  const [history, setHistory] = useState<ImportBatch[]>([])
  const [file, setFile] = useState<File | null>(null)
  const [loading, setLoading] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [progress, setProgress] = useState(0)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)
  const [selectedRows, setSelectedRows] = useState<number[]>([])
  const [editingRow, setEditingRow] = useState<ImportRow | null>(null)
  const [editValues, setEditValues] = useState<Record<string, string>>({})
  const [rowBusy, setRowBusy] = useState<number | null>(null)

  const refresh = useCallback(async (id: number) => {
    setLoading(true)
    setError(null)
    try {
      const [nextBatch, nextRows] = await Promise.all([fetchImportBatch(id), fetchImportPreview(id)])
      setBatch(nextBatch)
      setRows(nextRows)
      setSelectedRows((current) => current.filter((rowId) => nextRows.some((row) => row.id === rowId && row.status === 'VALID')))
    } catch (reason) {
      setError(messageOf(reason))
    } finally { setLoading(false) }
  }, [])

  useEffect(() => {
    let active = true
    const ids = readBatchIds()
    if (!ids.length) return () => { active = false }
    void Promise.all(ids.map((id) => fetchImportBatch(id).catch(() => null))).then((batches) => {
      if (active) setHistory(batches.filter((item): item is ImportBatch => item !== null))
    })
    return () => { active = false }
  }, [batch?.id, batch?.status])

  async function selectHistory(item: ImportBatch) {
    setSuccess(null)
    setBatch(item)
    setRows([])
    await refresh(item.id)
  }

  async function upload() {
    if (!file) return
    if (!file.name.toLowerCase().endsWith('.xlsx')) { setError('Only .xlsx workbooks are supported.'); return }
    setUploading(true); setProgress(0); setError(null); setSuccess(null); setBatch(null); setRows([])
    try {
      const created = await uploadImportWorkbook(file, setProgress)
      setBatch(created)
      rememberBatchId(created.id)
      setFile(null)
      const input = document.getElementById('import-workbook') as HTMLInputElement | null
      if (input) input.value = ''
      await refresh(created.id)
      if (created.status === 'FAILED') {
        setError(created.failureDetails ?? `Import batch ${created.id} failed validation.`)
      } else {
        setSuccess(`Import batch ${created.id} was uploaded. Review the preview before confirming selected valid rows.`)
      }
    } catch (reason) { setError(messageOf(reason)) }
    finally { setUploading(false); setProgress(0) }
  }

  async function runRowAction(row: ImportRow, action: 'exclude' | 'correct', values?: Record<string, string | number | null>) {
    if (!batch) return
    setRowBusy(row.id); setError(null); setSuccess(null)
    try {
      if (action === 'exclude') await excludeImportRow(batch.id, row.id)
      else if (values) await correctImportRow(batch.id, row.id, values)
      await refresh(batch.id)
      setEditingRow(null)
      setSuccess(action === 'exclude' ? `Source row ${row.sourceRowNumber} was excluded.` : `Source row ${row.sourceRowNumber} was corrected and revalidated.`)
    } catch (reason) {
      const extra = reason instanceof ApiClientError ? Object.values(reason.fieldErrors).join(' ') : ''
      setError([messageOf(reason), extra].filter(Boolean).join(' '))
    } finally { setRowBusy(null) }
  }

  function openCorrection(row: ImportRow) {
    const initial: Record<string, string> = {}
    for (const field of CORRECTABLE_FIELDS) {
      const value = row.fields[field]
      initial[field] = field.includes('Date') ? dateInputValue(value) : value === null || value === undefined ? '' : String(value)
    }
    setEditValues(initial); setEditingRow(row); setError(null)
  }

  async function submitCorrection() {
    if (!editingRow) return
    const payload: Record<string, string | number | null> = {}
    for (const field of CORRECTABLE_FIELDS) {
      const previous = editingRow.fields[field]
      const next = editValues[field] ?? ''
      const oldValue = field.includes('Date') ? dateInputValue(previous) : previous === null || previous === undefined ? '' : String(previous)
      if (next === oldValue) continue
      if (field === 'Amount') {
        if (next.trim() === '') payload[field] = null
        else if (!Number.isFinite(Number(next))) { setError('Amount must be a valid number.'); return }
        else payload[field] = Number(next)
      } else payload[field] = next.trim() === '' ? null : next
    }
    if (Object.keys(payload).length === 0) { setError('Change at least one supported field before saving.'); return }
    await runRowAction(editingRow, 'correct', payload)
  }

  async function confirmBatch() {
    if (!batch || selectedRows.length === 0) return
    setLoading(true); setError(null); setSuccess(null)
    try {
      const confirmed = await confirmImportBatch(batch.id, selectedRows)
      setBatch(confirmed); setSelectedRows([])
      await refresh(batch.id)
      let target = exhibitions.find((item) => item.code === confirmed.exhibitionCode)
      if (!target) {
        const latestCatalogue = await fetchExhibitions()
        target = latestCatalogue.find((item) => item.code === confirmed.exhibitionCode)
        await reloadExhibitions()
      }
      if (target) {
        setSelectedExhibitionId(target.id)
        setSuccess(`Batch ${batch.id} was confirmed for ${target.name}. Revenue and ordinary OPEX records remain pending financial confirmation; imported Financial Plans remain Draft.`)
      } else {
        await reloadExhibitions()
        setError(`Batch ${batch.id} was confirmed for Exhibition code ${confirmed.exhibitionCode}, but that code was not found in the current catalogue. The imported records remain persisted; refresh the catalogue before navigating to them.`)
      }
    } catch (reason) { setError(messageOf(reason)) }
    finally { setLoading(false) }
  }

  async function cancelBatch() {
    if (!batch || batch.status !== 'PREVIEW_READY') return
    if (!window.confirm(`Cancel import batch ${batch.id}? This does not delete the uploaded batch history.`)) return
    setLoading(true); setError(null); setSuccess(null)
    try {
      await cancelImportBatch(batch.id)
      await refresh(batch.id)
      setSuccess(`Import batch ${batch.id} was cancelled.`)
    } catch (reason) { setError(messageOf(reason)) }
    finally { setLoading(false) }
  }

  const groups = useMemo(() => GROUPS.map((group) => ({ ...group, rows: rows.filter((row) => row.type === group.type) })).filter((group) => group.rows.length > 0), [rows])
  const batchOpen = batch?.status === 'PREVIEW_READY'
  const validCount = rows.filter((row) => row.status === 'VALID').length
  const batchExhibition = batch ? exhibitions.find((item) => item.code === batch.exhibitionCode) : undefined
  const createdTypes = new Set(rows.filter((row) => row.persistedRecordId !== null).map((row) => row.type))

  return <div className="excel-import-page">
    <section className="welcome-row">
      <div><p className="section-kicker">CONTROLLED WORKBOOK WORKFLOW</p><h2>Excel Import</h2><p className="welcome-copy">Upload, review and confirm workbook data. The workbook Exhibition sheet determines its catalogue Exhibition.</p></div>
      {batchExhibition?.financialDataSynthetic && <span className="synthetic-pill">SYNTHETIC DATA</span>}
    </section>

    {error && <div className="import-alert import-alert-error" role="alert"><AlertCircle size={17} />{error}<button type="button" className="table-action-button" onClick={() => setError(null)} aria-label="Dismiss error"><X size={15} /></button></div>}
    {success && <div className="import-alert import-alert-success" role="status"><CheckCircle2 size={17} />{success}</div>}

    <section className="import-upload-card card-surface">
      <div className="import-section-title"><div className="import-title-icon"><FileSpreadsheet size={19} /></div><div><h3>Upload workbook</h3><p>Only .xlsx is supported. Upload creates a reviewable batch; it does not immediately confirm financial records.</p></div></div>
      <div className="import-upload-controls">
        <label className="import-file-picker" htmlFor="import-workbook"><Upload size={16} /><span>{file?.name ?? 'Choose an .xlsx workbook'}</span><input id="import-workbook" type="file" accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" disabled={uploading} onChange={(event) => { setError(null); setFile(event.target.files?.[0] ?? null) }} /></label>
        <button type="button" className="button button-primary" onClick={() => void upload()} disabled={!file || uploading}>{uploading ? `Uploading${progress ? ` ${progress}%` : '...'}` : 'Upload and preview'}</button>
      </div>
      {uploading && <div className="import-progress" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={progress}><span style={{ width: `${progress}%` }} /></div>}
      <p className="import-muted">The workbook’s Exhibition sheet identifies its catalogue Exhibition. The selected Exhibition in the app is context only; the backend validates the workbook identity.</p>
    </section>

    <section className="import-history-card card-surface">
      <div className="import-section-title"><div><h3>Recent import history</h3><p>Previously opened batches from this browser session.</p></div><button type="button" className="button button-secondary" disabled={!batch || loading} onClick={() => batch && void refresh(batch.id)}><RefreshCw size={14} /> Refresh batch</button></div>
      {history.length === 0 ? <p className="import-muted">No batches in this browser session yet. The backend does not provide a global batch-list endpoint.</p> : <div className="import-history-list">{history.map((item) => <button type="button" key={item.id} className={`import-history-item ${batch?.id === item.id ? 'selected' : ''}`} onClick={() => void selectHistory(item)}><span><strong>{item.filename}</strong><small>Batch {item.id} · {item.exhibitionCode}</small></span><span className={`import-batch-status import-batch-${item.status.toLowerCase()}`}>{statusLabel(item.status)}</span></button>)}</div>}
    </section>

    {loading && <div className="state-panel compact" role="status"><span className="spinner" />Loading import batch...</div>}
    {!loading && !batch && <div className="state-panel import-empty" role="status"><div><strong>No batch selected</strong><p>Upload an .xlsx workbook or select a recent batch to inspect its preview and status.</p></div></div>}
    {!loading && batch && <>
      <section className="import-batch-card card-surface">
        <div className="import-section-title"><div><p className="section-kicker">IMPORT BATCH {batch.id}</p><h3>{batch.filename}</h3><p>{batchExhibition ? `${batchExhibition.name} · ` : ''}{batch.exhibitionCode} · Uploaded {new Date(batch.uploadedAt).toLocaleString()}</p></div><span className={`import-batch-status import-batch-${batch.status.toLowerCase()}`}>{statusLabel(batch.status)}</span></div>
        {batch.failureDetails && <div className="import-alert import-alert-error"><AlertCircle size={17} />{batch.failureDetails}</div>}
        {batch.warnings.length > 0 && <div className="import-alert import-alert-warning"><AlertCircle size={17} /><div><strong>Workbook warnings</strong><ul>{batch.warnings.map((warning, index) => <li key={`${index}-${warning}`}>{warning}</li>)}</ul></div></div>}
        <div className="import-counts">{Object.entries(batch.rowCounts).map(([status, count]) => <div key={status}><span>{statusLabel(status)}</span><strong>{count}</strong></div>)}</div>
        {batch.confirmedAt && <p className="import-muted">Batch confirmation recorded {new Date(batch.confirmedAt).toLocaleString()}. This is separate from individual Revenue and OPEX financial confirmation.</p>}
      </section>

      <section className="import-preview-card card-surface">
        <div className="import-section-title"><div><h3>Import preview</h3><p>{rows.length} financial row{rows.length === 1 ? '' : 's'} returned by the backend. Rows are grouped by workbook section.</p></div>
          {batchOpen && <div className="import-batch-actions"><button type="button" className="button button-secondary" disabled={loading} onClick={() => void cancelBatch()}>Cancel batch</button><button type="button" className="button button-primary" disabled={loading || selectedRows.length === 0} onClick={() => void confirmBatch()}>Confirm {selectedRows.length || ''} selected valid rows</button></div>}
        </div>
        {batchOpen && <p className="import-confirm-note">Select only the rows you intend to import. Only Valid rows can be confirmed. Imported Revenue and ordinary OPEX remain pending financial confirmation; imported Financial Plans remain Draft.</p>}
        {batchOpen && <p className="import-muted">Duplicate and Conflict rows remain distinct and are not overwritten. Use Exclude where appropriate; only Invalid rows support field correction.</p>}
        {rows.length === 0 && <div className="state-panel import-empty" role="status"><div><strong>No preview rows</strong><p>{batch.status === 'FAILED' ? 'The failed batch has no preview rows to review.' : 'The backend returned no financial rows for this batch.'}</p></div></div>}
        {groups.map((group) => <div className="import-row-group" key={group.type}>
          <h4>{group.title}<span>{group.rows.length}</span></h4>
          <div className="import-rows-list">{group.rows.map((row) => <ImportRowCard key={row.id} row={row} open={batchOpen} busy={rowBusy === row.id} checked={selectedRows.includes(row.id)} onCheck={(checked) => setSelectedRows((current) => checked ? [...current, row.id] : current.filter((id) => id !== row.id))} onCorrect={() => openCorrection(row)} onExclude={() => void runRowAction(row, 'exclude')} />)}</div>
        </div>)}
        {batch.status === 'CONFIRMED' && rows.some((row) => row.persistedRecordId !== null) && <div className="import-created-records"><h4>Created financial record IDs · {batchExhibition?.name ?? batch.exhibitionCode}</h4>{rows.filter((row) => row.persistedRecordId !== null).map((row) => <span key={row.id}>{GROUPS.find((g) => g.type === row.type)?.title} · source row {row.sourceRowNumber}: <strong>{row.persistedRecordId}</strong></span>)}{batchExhibition && <nav className="import-batch-actions" aria-label="Open imported records">{createdTypes.has('REVENUE') && <Link className="button button-secondary" to="/revenue">Open Revenue</Link>}{createdTypes.has('OPERATING_EXPENSE') && <Link className="button button-secondary" to="/operating-expenses">Open Operating Expenses</Link>}{createdTypes.has('FINANCIAL_PLAN') && <Link className="button button-secondary" to="/financial-plans">Open Financial Plans</Link>}</nav>}</div>}
        {validCount === 0 && batchOpen && <p className="import-muted">There are no currently Valid rows available for confirmation.</p>}
      </section>
    </>}

    {editingRow && <div className="revenue-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget && rowBusy === null) setEditingRow(null) }}><section className="import-correction-modal" role="dialog" aria-modal="true" aria-labelledby="import-correction-title">
      <div className="revenue-modal-heading"><div><p className="section-kicker">CORRECT INVALID ROW</p><h2 id="import-correction-title">Source row {editingRow.sourceRowNumber}</h2></div><button type="button" className="table-action-button" onClick={() => setEditingRow(null)} disabled={rowBusy !== null} aria-label="Close correction"><X size={18} /></button></div>
      <p className="import-muted">Only backend-supported fields are editable. Transaction identity and row type are not editable.</p>
      <div className="import-correction-fields">{CORRECTABLE_FIELDS.map((field) => <label key={field}>{field}{field.includes('Date') ? <input type="date" value={editValues[field] ?? ''} disabled={rowBusy !== null} onChange={(event) => setEditValues((current) => ({ ...current, [field]: event.target.value }))} /> : <input type={field === 'Amount' ? 'number' : 'text'} step={field === 'Amount' ? 'any' : undefined} value={editValues[field] ?? ''} disabled={rowBusy !== null} onChange={(event) => setEditValues((current) => ({ ...current, [field]: event.target.value }))} />}</label>)}</div>
      {editingRow.errors.length > 0 && <ul className="import-row-errors">{editingRow.errors.map((item, index) => <li key={`${index}-${item}`}>{item}</li>)}</ul>}
      <div className="approval-modal-actions"><button type="button" className="button button-secondary" onClick={() => setEditingRow(null)} disabled={rowBusy !== null}>Close</button><button type="button" className="button button-primary" onClick={() => void submitCorrection()} disabled={rowBusy !== null}>{rowBusy === editingRow.id ? 'Saving...' : 'Save correction and revalidate'}</button></div>
    </section></div>}
  </div>
}

function ImportRowCard({ row, open, busy, checked, onCheck, onCorrect, onExclude }: { row: ImportRow; open: boolean; busy: boolean; checked: boolean; onCheck: (checked: boolean) => void; onCorrect: () => void; onExclude: () => void }) {
  const values = Object.entries(row.fields)
  return <article className="import-row-card">
    <div className="import-row-topline"><div className="import-row-identity">{open && row.status === 'VALID' && <input type="checkbox" aria-label={`Select valid source row ${row.sourceRowNumber}`} checked={checked} onChange={(event) => onCheck(event.target.checked)} />}<strong>Row {row.sourceRowNumber}</strong><StatusBadge status={row.status} />{row.persistedRecordId !== null && <span className="import-record-id">Record ID {row.persistedRecordId}</span>}</div>
      {open && <div className="import-row-actions">{row.status === 'INVALID' && <button type="button" className="button button-secondary" onClick={onCorrect} disabled={busy}>Correct</button>}{row.status !== 'EXCLUDED' && <button type="button" className="button button-quiet" onClick={onExclude} disabled={busy}>{busy ? 'Saving...' : 'Exclude row'}</button>}</div>}
    </div>
    <dl className="import-fields-grid">{values.map(([key, value]) => <div key={key}><dt>{key}</dt><dd>{displayValue(key, value)}</dd></div>)}</dl>
    {row.errors.length > 0 && <ul className="import-row-errors">{row.errors.map((item, index) => <li key={`${index}-${item}`}>{item}</li>)}</ul>}
  </article>
}
