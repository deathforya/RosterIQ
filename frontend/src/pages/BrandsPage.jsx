import { useQuery } from '@tanstack/react-query'
import { brandService } from '../services/domainServices'

export default function BrandsPage() {
  const brands = useQuery({ queryKey: ['brands'], queryFn: () => brandService.list({ size: 50 }) })
  return (
    <div className="space-y-4">
      <div className="overflow-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full text-sm">
          <thead className="bg-slate-50"><tr><th className="px-3 py-2 text-left">Name</th><th className="px-3 py-2 text-left">Industry</th><th className="px-3 py-2 text-left">Status</th></tr></thead>
          <tbody>
            {(brands.data?.content || []).map((b) => (
              <tr key={b.id} className="border-t border-slate-100">
                <td className="px-3 py-2">{b.name}</td>
                <td className="px-3 py-2">{b.industry}</td>
                <td className="px-3 py-2">{b.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {brands.isLoading && <p className="text-sm text-slate-500">Loading…</p>}
    </div>
  )
}
