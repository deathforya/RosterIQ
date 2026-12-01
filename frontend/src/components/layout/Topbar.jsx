import { Link } from 'react-router-dom'
import { ChevronRight, Menu, PanelLeft, UserRound } from 'lucide-react'
import { useSidebar } from '../../hooks/useSidebar.js'
import { useAuth } from '../../hooks/useAuth.js'
import { useMediaQuery } from '../../hooks/useMediaQuery.js'
import { label } from '../../utils/format.js'

export default function Topbar({ title }) {
  const { user } = useAuth()
  const { toggle, toggleCollapsed, isOpen, collapsed } = useSidebar()
  const desktop = useMediaQuery('(min-width: 921px)')
  const expanded = desktop ? !collapsed : isOpen
  const actionLabel = expanded ? 'Collapse navigation' : 'Open navigation'

  function handleToggle(event) {
    event.stopPropagation()
    if (desktop) toggleCollapsed()
    else toggle()
  }

  return (
    <header className="topbar">
      <button
        type="button"
        className="icon-btn nav-toggle"
        onClick={handleToggle}
        aria-controls="sidebar"
        aria-expanded={expanded}
        aria-label={actionLabel}
        title={actionLabel}
      >
        <Menu size={19} />
      </button>

      <div className="crumb">
        <PanelLeft size={15} aria-hidden="true" />
        <span>Workspace</span>
        <ChevronRight size={13} aria-hidden="true" />
        <strong>{title}</strong>
      </div>

      <Link to="/settings" className="account" aria-label="Account settings">
        <span className="avatar"><UserRound size={16} aria-hidden="true" /></span>
        <div>
          <strong>{user?.username || 'Account'}</strong>
          <small>{label(user?.role || 'user')}</small>
        </div>
      </Link>
    </header>
  )
}
