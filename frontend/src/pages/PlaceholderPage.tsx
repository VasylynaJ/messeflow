import { ArrowUpRight, CircleCheck } from 'lucide-react'
import type { NavigationItem } from '../components/navigation'

export function PlaceholderPage({ item }: { item: NavigationItem }) {
  const Icon = item.icon
  return (
    <section className="phase-placeholder card-surface">
      <span className="placeholder-icon"><Icon size={23} /></span>
      <p className="section-kicker">FRONTEND ROADMAP</p>
      <h2>{item.label}</h2>
      <p className="placeholder-copy">{item.description}. This screen is planned for a later frontend phase.</p>
      <div className="placeholder-status"><CircleCheck size={16} /><span>Backend API available</span><ArrowUpRight size={14} /></div>
    </section>
  )
}
