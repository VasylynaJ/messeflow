import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { AppShell } from './components/AppShell'
import { navigationItems } from './components/navigation'
import { ExhibitionProvider } from './context/ExhibitionContext'
import { PlaceholderPage } from './pages/PlaceholderPage'
import { ExhibitionsPage } from './pages/ExhibitionsPage'
import { RevenuePage } from './pages/RevenuePage'
import { OperatingExpensesPage } from './pages/OperatingExpensesPage'
import { FinancialPlansPage } from './pages/FinancialPlansPage'
import { ExcelImportPage } from './pages/ExcelImportPage'

const DashboardPage = lazy(() => import('./pages/DashboardPage').then((module) => ({ default: module.DashboardPage })))
const FinancialAnalyticsPage = lazy(() => import('./pages/FinancialAnalyticsPage').then((module) => ({ default: module.FinancialAnalyticsPage })))

function App() {
  return (
    <ExhibitionProvider>
      <Routes>
        <Route element={<AppShell />}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<Suspense fallback={<div className="state-panel">Loading dashboard...</div>}><DashboardPage /></Suspense>} />
          <Route path="exhibitions" element={<ExhibitionsPage />} />
          <Route path="revenue" element={<RevenuePage />} />
          <Route path="operating-expenses" element={<OperatingExpensesPage />} />
          <Route path="financial-plans" element={<FinancialPlansPage />} />
          <Route path="import" element={<ExcelImportPage />} />
          <Route path="analytics" element={<Suspense fallback={<div className="state-panel">Loading analytics...</div>}><FinancialAnalyticsPage /></Suspense>} />
          {navigationItems.filter((item) => item.path !== '/dashboard' && item.path !== '/exhibitions' && item.path !== '/revenue' && item.path !== '/operating-expenses' && item.path !== '/financial-plans' && item.path !== '/import' && item.path !== '/analytics').map((item) => (
            <Route key={item.path} path={item.path.slice(1)} element={<PlaceholderPage item={item} />} />
          ))}
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Route>
      </Routes>
    </ExhibitionProvider>
  )
}

export default App
