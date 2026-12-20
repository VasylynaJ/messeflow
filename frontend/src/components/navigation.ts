import {
  BarChart3,
  BriefcaseBusiness,
  ChartNoAxesCombined,
  ClipboardList,
  FileSpreadsheet,
  LayoutDashboard,
  ReceiptText,
} from 'lucide-react'
import type { LucideIcon } from 'lucide-react'

export interface NavigationItem {
  label: string
  path: string
  icon: LucideIcon
  description: string
}

export const navigationItems: NavigationItem[] = [
  { label: 'Dashboard', path: '/dashboard', icon: LayoutDashboard, description: 'Financial overview' },
  { label: 'Exhibitions', path: '/exhibitions', icon: BriefcaseBusiness, description: 'Supported exhibition catalogue' },
  { label: 'Revenue', path: '/revenue', icon: ChartNoAxesCombined, description: 'Revenue transactions' },
  { label: 'Operating Expenses', path: '/operating-expenses', icon: ReceiptText, description: 'Operating expense records' },
  { label: 'Financial Plans', path: '/financial-plans', icon: ClipboardList, description: 'Plans and approvals' },
  { label: 'Excel Import', path: '/import', icon: FileSpreadsheet, description: 'Workbook import workflow' },
  { label: 'Analytics', path: '/analytics', icon: BarChart3, description: 'KPI and exhibition comparisons' },
]
