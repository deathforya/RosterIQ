import { LogOut, Menu } from 'lucide-react'
import { useSidebar } from '../../hooks/useSidebar.js'
import { Button } from '../ui/button.jsx'
import { useAuth } from '../../hooks/useAuth.js'

export default function Topbar({ title }) {
  const { toggle } = useSidebar()
  const { user, logout } = useAuth()

  return (
    <header className="sticky top-0 z-20 flex h-16 items-center gap-3 border-b border-slate-200 bg-white px-4 sm:px-6 lg:px-8">
      <Button
        variant="ghost"
        size="icon"
        className="lg:hidden"
        onClick={toggle}
        aria-label="Open navigation"
      >
        <Menu className="h-5 w-5" />
      </Button>

      <div className="min-w-0 flex-1">
        <p className="text-[11px] font-medium uppercase tracking-wider text-slate-400">
          RosterIQ / Workspace
        </p>
        <h2 className="truncate text-sm font-semibold text-slate-900">{title}</h2>
      </div>

      <span className="hidden text-xs text-slate-500 sm:inline">{user?.username}</span>
      <button onClick={logout} className="rounded-md border border-slate-200 px-2 py-1 text-xs text-slate-600">
        <LogOut className="inline h-3 w-3" /> Sign out
      </button>
    </header>
  )
}
