import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { leaveService } from '../services/domainServices'

export default function LeavesHolidaysPage() {
  const qc = useQueryClient()
  const leaves = useQuery({ queryKey: ['leaves'], queryFn: () => leaveService.list({ size: 50 }) })

  const approve = useMutation({ mutationFn: (id) => leaveService.approve(id), onSuccess: () => qc.invalidateQueries({ queryKey: ['leaves'] }) })
  const reject = useMutation({ mutationFn: (id) => leaveService.reject(id), onSuccess: () => qc.invalidateQueries({ queryKey: ['leaves'] }) })

  return (
    <div className="space-y-4">
      <div className="overflow-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full text-sm">
          <thead className="bg-slate-50"><tr><th className="px-3 py-2 text-left">Employee</th><th className="px-3 py-2 text-left">Type</th><th className="px-3 py-2 text-left">Period</th><th className="px-3 py-2 text-left">Status</th><th className="px-3 py-2 text-left">Actions</th></tr></thead>
          <tbody>
            {(leaves.data?.content || []).map((l) => (
              <tr key={l.id} className="border-t border-slate-100">
                <td className="px-3 py-2">{l.employeeName || l.employeeId}</td>
                <td className="px-3 py-2">{l.leaveType}</td>
                <td className="px-3 py-2">{l.startDate} → {l.endDate}</td>
                <td className="px-3 py-2">{l.status}</td>
                <td className="px-3 py-2 space-x-2">
                  {l.status === 'PENDING' && (
                    <>
                      <button onClick={() => approve.mutate(l.id)} className="text-xs text-emerald-600">Approve</button>
                      <button onClick={() => reject.mutate(l.id)} className="text-xs text-red-600">Reject</button>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {leaves.isLoading && <p className="text-sm text-slate-500">Loading…</p>}
    </div>
  )
}
