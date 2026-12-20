import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { Activity, ChevronDown, CircleHelp } from 'lucide-react'
import { navigationItems } from './navigation'
import { useExhibitions } from '../context/ExhibitionContext'

export function AppShell() {
  const location = useLocation()
  const { exhibitions, selectedExhibition, selectedExhibitionId, setSelectedExhibitionId, loading } = useExhibitions()
  const currentPage = navigationItems.find((item) => location.pathname.startsWith(item.path)) ?? navigationItems[0]

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <NavLink className="brand" to="/dashboard" aria-label="MesseFlow dashboard">
          <span className="brand-mark"><Activity size={21} strokeWidth={2.5} /></span>
          <span className="brand-name">Messe<span>Flow</span></span>
        </NavLink>

        <div className="sidebar-caption">WORKSPACE</div>
        <nav className="primary-nav" aria-label="Primary navigation">
          {navigationItems.map(({ label, path, icon: Icon }) => (
            <NavLink key={path} to={path} className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
              <Icon size={18} strokeWidth={1.8} aria-hidden="true" />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="workspace-card">
            <span className="workspace-dot" />
            <div><strong>Demo workspace</strong><small>Local environment</small></div>
          </div>
          <div className="sidebar-version">MESSEFLOW · MVP</div>
        </div>
      </aside>

      <div className="main-column">
        <header className="topbar">
          <div className="page-context">
            <span className="eyebrow">FINANCIAL OPERATIONS</span>
            <h1>{currentPage.label}</h1>
          </div>
          <div className="topbar-actions">
            <label className="exhibition-select-wrap">
              <span className="select-label">EXHIBITION</span>
              <span className="select-control">
                <select
                  aria-label="Select exhibition"
                  value={selectedExhibitionId ?? ''}
                  disabled={loading || exhibitions.length === 0}
                  onChange={(event) => setSelectedExhibitionId(Number(event.target.value))}
                >
                  {exhibitions.length === 0 && <option value="">No exhibitions</option>}
                  {exhibitions.map((exhibition) => (
                    <option key={exhibition.id} value={exhibition.id}>
                      {exhibition.name} · {exhibition.code}
                    </option>
                  ))}
                </select>
                <ChevronDown size={15} aria-hidden="true" />
              </span>
            </label>
            {selectedExhibition?.financialDataSynthetic && <span className="synthetic-pill">DEMO DATA</span>}
            <div className="header-divider" />
            <button type="button" className="icon-button help-button" aria-label="Help and project information" title="MesseFlow MVP">
              <CircleHelp size={19} />
            </button>
          </div>
        </header>
        <main className="page-content"><Outlet /></main>
        <footer className="app-footer"><span>MesseFlow Financial Management</span><span>MVP Frontend</span></footer>
      </div>
    </div>
  )
}
