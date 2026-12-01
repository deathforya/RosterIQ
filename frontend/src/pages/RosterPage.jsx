import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { rosterService, brandService, podService, processService, employeeService, assignmentService, weeklyOffService, leaveService, availabilityService } from '../services/domainServices'

const months = ['January','February','March','April','May','June','July','August','September','October','November','December']
const views = ['company', 'pod', 'brand', 'process', 'employee']

export default function RosterPage() {
  const [view, setView] = useState('company')
  const [year, setYear] = useState(() => new Date().getFullYear())
  const [month, setMonth] = useState(() => new Date().getMonth() + 1)
  const [brandId, setBrandId] = useState('')
  const [podId, setPodId] = useState('')
  const [processId, setProcessId] = useState('')
  const [employeeId, setEmployeeId] = useState('')
  const [selectedRosterId, setSelectedRosterId] = useState(null)
  const qc = useQueryClient()

  const brands = useQuery({ queryKey: ['brands'], queryFn: () => brandService.list({ size: 100 }) })
  const pods = useQuery({ queryKey: ['pods'], queryFn: () => podService.list({ size: 100 }) })
  const processes = useQuery({ queryKey: ['processes'], queryFn: () => processService.list({ size: 100 }) })
  const employees = useQuery({ queryKey: ['employees'], queryFn: () => employeeService.list({ size: 200 }) })

  const listParams = {
    month, year,
    brandId: view === 'brand' ? (brandId || undefined) : undefined,
    podId: view === 'pod' ? (podId || undefined) : undefined,
    size: 50,
  }
  const rosters = useQuery({ queryKey: ['rosters', listParams], queryFn: () => rosterService.list(listParams) })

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
    mutationFn: () => rosterService.generate({ month, year, brandId: brandId || null, podId: podId || null, region: 'IN' }),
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

  const deleteEntry = useMutation({
    mutationFn: (entryId) => rosterService.deleteEntry(rosterId, entryId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['rosterEntries', rosterId] })
      qc.invalidateQueries({ queryKey: ['rosterConflicts', rosterId] })
    },
  })

  const daysInMonth = new Date(year, month, 0).getDate()
  const dates = Array.from({ length: daysInMonth }, (_, i) => i + 1)

  const filteredEntries = useMemo(() => {
    let list = entries.data?.content || []
    if (view === 'process' && processId) list = list.filter((e) => e.processId === processId)
    if (view === 'employee' && employeeId) list = list.filter((e) => e.employeeId === employeeId)
    if (view === 'brand' && brandId) list = list.filter((e) => e.brandId === brandId)
    if (view === 'pod' && podId) {
      // entries don't carry pod; keep all for selected roster
    }
    return list
  }, [entries.data, view, processId, employeeId, brandId, podId])

  const employeeRows = useMemo(() => {
    const map = new Map()
    for (const e of filteredEntries) {
      if (!map.has(e.employeeId)) map.set(e.employeeId, { name: e.employeeName, cells: {} })
      map.get(e.employeeId).cells[e.scheduledDate] = e
    }
    return [...map.entries()]
  }, [filteredEntries])

  const empDetail = useQuery({
    queryKey: ['employeeDetail', employeeId],
    queryFn: async () => {
      const emp = await employeeService.get(employeeId)
      const assigns = await assignmentService.byEmployee(employeeId).catch(() => ({ content: [] }))
      const offs = await weeklyOffService.byEmployee(employeeId).catch(() => ({ content: [] }))
      const leaves = await leaveService.byEmployee(employeeId).catch(() => ({ content: [] }))
      const avail = await availabilityService.byEmployee(employeeId).catch(() => ({ content: [] }))
      return { emp, assigns, offs, leaves, avail }
    },
    enabled: view === 'employee' && !!employeeId,
  })

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        {views.map((v) => (
          <button key={v} onClick={() => setView(v)}
            className={`rounded-md border px-3 py-1.5 text-sm ${view === v ? 'bg-slate-900 text-white' : 'border-slate-300'}`}>
            {v}
          </button>
        ))}
      </div>

      <div className="flex flex-wrap items-center gap-3">
        <select className="rounded-md border border-slate-300 px-2 py-1 text-sm" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
          {months.map((m, i) => <option key={m} value={i + 1}>{m}</option>)}
        </select>
        <input type="number" className="w-24 rounded-md border border-slate-300 px-2 py-1 text-sm" value={year} onChange={(e) => setYear(Number(e.target.value))} />

        {view === 'brand' && (
          <select className="rounded-md border border-slate-300 px-2 py-1 text-sm" value={brandId} onChange={(e) => setBrandId(e.target.value)}>
            <option value="">Select brand</option>
            {(brands.data?.content || []).map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
          </select>
        )}
        {view === 'pod' && (
          <select className="rounded-md border border-slate-300 px-2 py-1 text-sm" value={podId} onChange={(e) => setPodId(e.target.value)}>
            <option value="">Select pod</option>
            {(pods.data?.content || []).map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select>
        )}
        {view === 'process' && (
          <select className="rounded-md border border-slate-300 px-2 py-1 text-sm" value={processId} onChange={(e) => setProcessId(e.target.value)}>
            <option value="">Select process</option>
            {(processes.data?.content || []).map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select>
        )}
        {view === 'employee' && (
          <select className="rounded-md border border-slate-300 px-2 py-1 text-sm" value={employeeId} onChange={(e) => setEmployeeId(e.target.value)}>
            <option value="">Select employee</option>
            {(employees.data?.content || []).map((e) => <option key={e.id} value={e.id}>{e.firstName} {e.lastName}</option>)}
          </select>
        )}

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
              {r.brandName || r.podName || 'All'} · {r.status}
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
                          <button onClick={() => deleteEntry.mutate(cell.id)} className="rounded bg-slate-100 px-1 py-0.5" title={`${cell.brandName} / ${cell.processName} (click to remove)`}>
                            {cell.brandName?.slice(0, 3)}
                          </button>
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

      {view === 'employee' && employeeId && empDetail.data && (
        <div className="rounded-lg border border-slate-200 bg-white p-4 text-sm">
          <h3 className="font-semibold">Employee details</h3>
          <p className="mt-1">{empDetail.data.emp.firstName} {empDetail.data.emp.lastName} · {empDetail.data.emp.employeeCode}</p>
          <div className="mt-2 grid gap-2 sm:grid-cols-2">
            <div>
              <p className="text-xs font-medium text-slate-500">Assignments</p>
              <ul className="text-xs">{(empDetail.data.assigns?.content || empDetail.data.assigns || []).map((a) => <li key={a.id}>{a.brandName} / {a.operationalProcessName || a.processName || a.processId}</li>)}</ul>
            </div>
            <div>
              <p className="text-xs font-medium text-slate-500">Weekly offs</p>
              <ul className="text-xs">{(empDetail.data.offs?.content || empDetail.data.offs || []).map((w) => <li key={w.id}>{w.dayOfWeek} ({w.effectiveFrom}–{w.effectiveTo || '∞'})</li>)}</ul>
            </div>
            <div>
              <p className="text-xs font-medium text-slate-500">Approved leaves</p>
              <ul className="text-xs">{(empDetail.data.leaves?.content || empDetail.data.leaves || []).filter((l) => l.status === 'APPROVED').map((l) => <li key={l.id}>{l.startDate} → {l.endDate}</li>)}</ul>
            </div>
            <div>
              <p className="text-xs font-medium text-slate-500">Availability overrides</p>
              <ul className="text-xs">{(empDetail.data.avail?.content || empDetail.data.avail || []).map((a) => <li key={a.id}>{a.date}: {a.status}</li>)}</ul>
            </div>
          </div>
        </div>
      )}

      {generate.isError && <p className="text-sm text-red-600">{generate.error?.response?.data?.message || 'Generation failed'}</p>}
      {entries.isLoading && <p className="text-sm text-slate-500">Loading entries…</p>}
    </div>
  )
}
