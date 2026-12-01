import { useQuery } from '@tanstack/react-query'
import { employeeService, rosterService, leaveService } from '../services/domainServices'

export default function OverviewPage() {
  const employees = useQuery({ queryKey: ['employees'], queryFn: () => employeeService.list({ size: 1 }) })
  const rosters = useQuery({ queryKey: ['rosters'], queryFn: () => rosterService.list({ size: 1 }) })
  const leaves = useQuery({ queryKey: ['leaves'], queryFn: () => leaveService.list({ status: 'PENDING', size: 1 }) })

  const cards = [
    { label: 'Employees', value: employees.data?.totalElements ?? '—' },
    { label: 'Rosters', value: rosters.data?.totalElements ?? '—' },
    { label: 'Pending leaves', value: leaves.data?.totalElements ?? '—' },
  ]

  return (
    <div className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-3">
        {cards.map((c) => (
          <div key={c.label} className="rounded-lg border border-slate-200 bg-white p-4">
            <p className="text-xs uppercase text-slate-500">{c.label}</p>
            <p className="mt-2 text-2xl font-semibold text-slate-900">{c.value}</p>
          </div>
        ))}
      </div>
      <p className="text-sm text-slate-500">Use Roster page to generate and validate monthly rosters.</p>
    </div>
  )
}
