import { useAuth } from '../hooks/useAuth'

export default function SettingsPage() {
  const { user, logout } = useAuth()
  return (
    <div className="space-y-4">
      <div className="rounded-lg border border-slate-200 bg-white p-4">
        <p className="text-sm text-slate-700">Signed in as {user?.username}</p>
        <p className="text-xs text-slate-500">Role: {user?.role}</p>
      </div>
      <button onClick={logout} className="rounded-md bg-slate-900 px-3 py-2 text-sm text-white">Sign out</button>
    </div>
  )
}
