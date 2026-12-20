import { useNavigate } from 'react-router-dom'
import { ArrowRight, Building2, CircleAlert, RefreshCw } from 'lucide-react'
import { useExhibitions } from '../context/ExhibitionContext'

function displayDate(value?: string | null) {
  if (!value) return 'Not provided'
  const parsed = new Date(`${value}T12:00:00`)
  return Number.isNaN(parsed.getTime())
    ? 'Not provided'
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(parsed)
}

export function ExhibitionsPage() {
  const { exhibitions, selectedExhibitionId, setSelectedExhibitionId, loading, error, reload } = useExhibitions()
  const navigate = useNavigate()

  function openDashboard(exhibitionId: number) {
    setSelectedExhibitionId(exhibitionId)
    void navigate('/dashboard')
  }

  return (
    <div className="exhibitions-page">
      <section className="welcome-row">
        <div>
          <p className="section-kicker">CATALOGUE</p>
          <h2>Supported exhibitions</h2>
          <p className="welcome-copy">Browse the exhibitions available in this MesseFlow workspace.</p>
        </div>
        {!loading && !error && exhibitions.length > 0 && (
          <span className="catalogue-count">{exhibitions.length} {exhibitions.length === 1 ? 'exhibition' : 'exhibitions'}</span>
        )}
      </section>

      {loading && <div className="state-panel" role="status"><span className="spinner" />Loading exhibition catalogue...</div>}

      {!loading && error && (
        <div className="state-panel error-panel" role="alert">
          <span className="state-icon error-icon"><CircleAlert size={20} /></span>
          <div><strong>Could not load exhibitions</strong><p>{error}</p></div>
          <button type="button" className="button button-secondary" onClick={() => void reload()}><RefreshCw size={15} /> Retry</button>
        </div>
      )}

      {!loading && !error && exhibitions.length === 0 && (
        <div className="state-panel empty-panel" role="status">
          <span className="state-icon"><Building2 size={20} /></span>
          <div><strong>No exhibitions in the catalogue</strong><p>Supported exhibitions will appear here when available.</p></div>
          <button type="button" className="button button-secondary" onClick={() => void reload()}><RefreshCw size={15} /> Refresh</button>
        </div>
      )}

      {!loading && !error && exhibitions.length > 0 && (
        <section className="exhibitions-grid" aria-label="Exhibition catalogue">
          {exhibitions.map((exhibition) => {
            const isSelected = exhibition.id === selectedExhibitionId
            const location = [exhibition.venue, exhibition.city].filter((value) => value?.trim()).join(', ')

            return (
              <article className={`exhibition-card card-surface${isSelected ? ' is-selected' : ''}`} key={exhibition.id}>
                <div className="exhibition-card-heading">
                  <span className="exhibition-card-icon"><Building2 size={19} /></span>
                  <div className="exhibition-title-group">
                    <h3>{exhibition.name}</h3>
                    <span className="code-chip">{exhibition.code}</span>
                  </div>
                  {isSelected && <span className="current-tag">Selected</span>}
                </div>

                <div className="exhibition-badges">
                  {exhibition.demoExhibition
                    ? <span className="demo-chip">Demo exhibition</span>
                    : <span className="standard-chip">Catalogue exhibition</span>}
                  {exhibition.financialDataSynthetic && <span className="synthetic-chip">Synthetic financial data</span>}
                </div>

                <dl className="exhibition-details">
                  <div><dt>Status</dt><dd>{exhibition.status?.trim() || 'Not provided'}</dd></div>
                  <div><dt>Dates</dt><dd>{displayDate(exhibition.startDate)} – {displayDate(exhibition.endDate)}</dd></div>
                  <div><dt>Venue and city</dt><dd>{location || 'Not provided'}</dd></div>
                </dl>

                <button type="button" className="exhibition-dashboard-link" onClick={() => openDashboard(exhibition.id)}>
                  View dashboard <ArrowRight size={15} />
                </button>
              </article>
            )
          })}
        </section>
      )}
    </div>
  )
}
