import { useQuery } from '@tanstack/react-query'
import { processService } from '../services/domainServices'

export default function ProcessesPage() {
  const processes = useQuery({ queryKey: ['processes'], queryFn: () => processService.list({ size: 50 }) })
  return (
    <div className="space-y-4">
      <div className="overflow-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full text-sm">
          <thead className="bg-slate-50"><tr><th className="px-3 py-2 text-left">Code</th><th className="px-3 py-2 text-left">Name</th><th className="px-3 py-2 text-left">Status</th></tr></thead>
          <tbody>
            {(processes.data?.content || []).map((p) => (
              <tr key={p.id} className="border-t border-slate-100">
                <td className="px-3 py-2">{p.code}</td>
                <td className="px-3 py-2">{p.name}</td>
                <td className="px-3 py-2">{p.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {processes.isLoading && <p className="text-sm text-slate-500">Loading…</p>}
    </div>
  )
}
