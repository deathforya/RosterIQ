import { X } from 'lucide-react'
import { NavLink } from 'react-router-dom'
import { useSidebar } from '../../hooks/useSidebar.js'
import { cn } from '../../utils/cn'
import { navigation } from '../../utils/navigation.js'
import mark from '../../assets/rosteriq-mark.svg'
import { Button } from '../ui/button.jsx'

export default function Sidebar() {
  const { isOpen, close } = useSidebar()

  return (
    <aside
      className={cn(
        'fixed inset-y-0 left-0 z-40 flex w-[264px] flex-col border-r border-slate-200 bg-white transition-transform duration-200 lg:translate-x-0',
        isOpen ? 'translate-x-0' : '-translate-x-full',
      )}
    >
      <div className="flex h-16 shrink-0 items-center justify-between border-b border-slate-200 px-5">
        <div className="flex items-center gap-2.5">
          <img src={mark} alt="" className="h-8 w-8" />
          <div className="leading-tight">
            <p className="text-sm font-semibold tracking-tight text-slate-900">
              RosterIQ
            </p>
            <p className="text-[11px] text-slate-500">Workforce operations</p>
          </div>
        </div>
        <Button
          variant="ghost"
          size="icon"
          className="lg:hidden"
          onClick={close}
          aria-label="Close navigation"
        >
          <X className="h-4 w-4" />
        </Button>
      </div>

      <nav
        className="flex-1 space-y-1 overflow-y-auto px-3 py-5"
        aria-label="Main navigation"
      >
        <p className="px-3 pb-2 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
          Workspace
        </p>
        {navigation.map(({ label, path, icon: Icon }) => (
          <NavLink
            key={path}
            to={path}
            onClick={close}
            className={({ isActive }) =>
              cn(
                'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                isActive
                  ? 'bg-slate-900 text-white'
                  : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900',
              )
            }
          >
            <Icon className="h-[18px] w-[18px] shrink-0" aria-hidden="true" />
            <span>{label}</span>
          </NavLink>
        ))}
      </nav>

      <div className="shrink-0 border-t border-slate-200 px-5 py-4">
        <p className="text-xs font-medium text-slate-700">Phase 0 · Foundation</p>
        <p className="mt-1 text-[11px] leading-relaxed text-slate-500">
          Platform setup and health monitoring.
        </p>
      </div>
    </aside>
  )
}
