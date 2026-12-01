import { useQuery } from '@tanstack/react-query'
import { podService } from '../services/domainServices'

export default function PodsPage() {
  const pods = useQuery({ queryKey: ['pods'], queryFn: () => podService.list({ size: 50 }) })
  return (
    <div className="space-y-4">
      <div className="overflow-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full text-sm">
          <thead className="bg-slate-50"><tr><th className="px-3 py-2 text-left">Name</th><th className="px-3 py-2 text-left">Lead</th></tr></thead>
          <tbody>
            {(pods.data?.content || []).map((p) => (
              <tr key={p.id} className="border-t border-slate-100">
                <td className="px-3 py-2">{p.name}</td>
                <td className="px-3 py-2">{p.leadName || '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {pods.isLoading && <p className="text-sm text-slate-500">Loading…</p>}
    </div>
  )
}
