import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { rosterService, brandService } from '../services/domainServices'

const months = ['January','February','March','April','May','June','July','August','September','October','November','December']

export default function RosterPage() {
  const [year, setYear] = useState(() => new Date().getFullYear())
  const [month, setMonth] = useState(() => new Date().getMonth() + 1)
  const [brandId, setBrandId] = useState('')
  const [selectedRosterId, setSelectedRosterId] = useState(null)
  const qc = useQueryClient()

  const brands = useQuery({ queryKey: ['brands'], queryFn: () => brandService.list({ size: 100 }) })
  const rosters = useQuery({ queryKey: ['rosters', month, year, brandId], queryFn: () => rosterService.list({ month, year, brandId: brandId || undefined, size: 50 }) })

  const selectedRoster = rosters.data?.content?.find((r) => r.id === selectedRosterId) || rosters.data?.content?.[0]
  const rosterId = selectedRoster?.id

  const entries = useQuery({
    queryKey: ['rosterEntries', rosterId],
    queryFn: () => rosterService.entries(rosterId, { size: 500 }),
    enabled: !!rosterId,
  })

  const conflicts = useQuery({
    queryKey: ['rosterConflicts', rosterId],
    queryFn: () => rosterService.conflicts(rosterId),
    enabled: !!rosterId,
  })

  const generate = useMutation({
    mutationFn: () => rosterService.generate({ month, year, brandId: brandId || null, region: 'IN' }),
    onSuccess: (data) => {
      setSelectedRosterId(data.rosterId)
      qc.invalidateQueries({ queryKey: ['rosters'] })
    },
  })

  const validate = useMutation({
    mutationFn: () => rosterService.validate(rosterId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['rosters'] })
      qc.invalidateQueries({ queryKey: ['rosterConflicts', rosterId] })
    },
  })

  const daysInMonth = new Date(year, month, 0).getDate()
  const dates = Array.from({ length: daysInMonth }, (_, i) => i + 1)

  const employeeRows = useMemo(() => {
    const map = new Map()
    for (const e of entries.data?.content || []) {
      if (!map.has(e.employeeId)) map.set(e.employeeId, { name: e.employeeName, cells: {} })
      map.get(e.employeeId).cells[e.scheduledDate] = e
    }
    return [...map.entries()]
  }, [entries.data])

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-3">
        <select className="rounded-md border border-slate-300 px-2 py-1 text-sm" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
          {months.map((m, i) => <option key={m} value={i + 1}>{m}</option>)}
        </select>
        <input type="number" className="w-24 rounded-md border border-slate-300 px-2 py-1 text-sm" value={year} onChange={(e) => setYear(Number(e.target.value))} />
        <select className="rounded-md border border-slate-300 px-2 py-1 text-sm" value={brandId} onChange={(e) => setBrandId(e.target.value)}>
          <option value="">All brands</option>
          {(brands.data?.content || []).map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
        </select>
        <button onClick={() => generate.mutate()} disabled={generate.isPending} className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white disabled:opacity-50">
          {generate.isPending ? 'Generating…' : 'Generate roster'}
        </button>
        {rosterId && (
          <button onClick={() => validate.mutate()} disabled={validate.isPending} className="rounded-md border border-slate-300 px-3 py-1.5 text-sm">
            {validate.isPending ? 'Validating…' : 'Validate'}
          </button>
        )}
      </div>

      {rosters.data?.content?.length > 1 && (
        <div className="flex gap-2 overflow-x-auto">
          {rosters.data.content.map((r) => (
            <button key={r.id} onClick={() => setSelectedRosterId(r.id)}
              className={`rounded-md border px-3 py-1 text-sm ${r.id === rosterId ? 'bg-slate-900 text-white' : 'border-slate-300'}`}>
              {r.brandName || 'All'} · {r.status}
            </button>
          ))}
        </div>
      )}

      {rosterId && (
        <div className="overflow-auto rounded-lg border border-slate-200 bg-white">
          <table className="min-w-full text-xs">
            <thead className="sticky top-0 z-10">
              <tr>
                <th className="sticky left-0 top-0 z-20 bg-slate-50 px-2 py-1 text-left">Employee</th>
                {dates.map((d) => <th key={d} className="bg-slate-50 px-1 py-1 text-center font-medium">{d}</th>)}
              </tr>
            </thead>
            <tbody>
              {employeeRows.length === 0 && (
                <tr><td colSpan={daysInMonth + 1} className="px-2 py-4 text-center text-slate-500">No entries</td></tr>
              )}
              {employeeRows.map(([id, row]) => (
                <tr key={id} className="border-t border-slate-100">
                  <td className="sticky left-0 bg-white px-2 py-1 font-medium">{row.name}</td>
                  {dates.map((d) => {
                    const dateStr = `${year}-${String(month).padStart(2, '0')}-${String(d).padStart(2, '0')}`
                    const cell = row.cells[dateStr]
                    return (
                      <td key={d} className="px-1 py-1 text-center">
                        {cell ? (
                          <span className="rounded bg-slate-100 px-1 py-0.5" title={cell.processName}>
                            {cell.brandName?.slice(0, 3)}
                          </span>
                        ) : (
                          <span className="text-slate-300">·</span>
                        )}
                      </td>
                    )
                  })}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {conflicts.data?.length > 0 && (
        <div className="rounded-lg border border-red-200 bg-red-50 p-3">
          <h3 className="text-sm font-semibold text-red-700">Conflicts ({conflicts.data.length})</h3>
          <ul className="mt-2 space-y-1 text-xs text-red-700">
            {conflicts.data.map((c, i) => (
              <li key={i}>{c.date} · {c.issueCode} · {c.message}</li>
            ))}
          </ul>
        </div>
      )}

      {generate.isError && <p className="text-sm text-red-600">{generate.error?.response?.data?.message || 'Generation failed'}</p>}
      {entries.isLoading && <p className="text-sm text-slate-500">Loading entries…</p>}
    </div>
  )
}
