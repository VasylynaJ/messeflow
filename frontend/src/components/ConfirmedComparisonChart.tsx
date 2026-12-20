import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { formatAmount, formatCompactCurrency } from './MetricCard'

export interface ComparisonChartValue {
  name: string
  amount: number
}

export function ConfirmedComparisonChart({ data }: { data: ComparisonChartValue[] }) {
  return (
    <div className="chart-wrap">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 16, right: 12, left: 8, bottom: 4 }}>
          <CartesianGrid vertical={false} stroke="var(--border-subtle)" strokeDasharray="4 4" />
          <XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fill: '#929DAC', fontSize: 12 }} />
          <YAxis axisLine={false} tickLine={false} tick={{ fill: '#929DAC', fontSize: 11 }} tickFormatter={formatCompactCurrency} />
          <Tooltip formatter={(value) => [typeof value === 'number' ? formatAmount(value) : value, 'Confirmed amount']} cursor={{ fill: '#222B36' }} />
          <Bar dataKey="amount" fill="#36C6B0" radius={[5, 5, 0, 0]} maxBarSize={62} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
