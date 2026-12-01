import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { employeeService } from '../services/domainServices'

export default function EmployeesPage() {
  const [search, setSearch] = useState('')
  const employees = useQuery({ queryKey: ['employees', search], queryFn: () => employeeService.list({ search: search || undefined, size: 50 }) })

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-3">
        <input className="rounded-md border border-slate-300 px-3 py-2 text-sm" placeholder="Search employees" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>
      <div className="overflow-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full text-sm">
          <thead className="bg-slate-50">
            <tr>
              <th className="px-3 py-2 text-left">Code</th>
              <th className="px-3 py-2 text-left">Name</th>
              <th className="px-3 py-2 text-left">Email</th>
              <th className="px-3 py-2 text-left">Status</th>
              <th className="px-3 py-2 text-left">Pod</th>
            </tr>
          </thead>
          <tbody>
            {(employees.data?.content || []).map((e) => (
              <tr key={e.id} className="border-t border-slate-100">
                <td className="px-3 py-2">{e.employeeCode}</td>
                <td className="px-3 py-2">{e.firstName} {e.lastName}</td>
                <td className="px-3 py-2">{e.email}</td>
                <td className="px-3 py-2">{e.status}</td>
                <td className="px-3 py-2">{e.podName || e.podId}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {employees.isLoading && <p className="text-sm text-slate-500">Loading…</p>}
      {employees.data?.content?.length === 0 && <p className="text-sm text-slate-500">No employees found.</p>}
    </div>
  )
}
