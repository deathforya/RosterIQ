import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth'

export function ProtectedRoute() {
  const { isAuthenticated, loading } = useAuth()
  if (loading) return <div className="p-6 text-sm text-slate-500">Loading session…</div>
  if (!isAuthenticated) return <Navigate to="/login" replace />
  return <Outlet />
}
