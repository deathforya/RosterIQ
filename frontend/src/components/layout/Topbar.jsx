import { Link } from 'react-router-dom'
import { ChevronRight, Menu, PanelLeft, UserRound } from 'lucide-react'
import { useSidebar } from '../../hooks/useSidebar.js'
import { useAuth } from '../../hooks/useAuth.js'
import { label } from '../../utils/format.js'

export default function Topbar({ title }) {
  const { user } = useAuth()
  const { toggle, toggleCollapsed, isOpen, collapsed } = useSidebar()
  const desktop = window.matchMedia('(min-width: 921px)').matches
  const expanded = desktop ? !collapsed : isOpen

  function handleToggle() {
    if (desktop) toggleCollapsed()
    else toggle()
  }

  return (
    <header className="topbar">
      <button
        className="icon-btn nav-toggle"
        onClick={handleToggle}
        aria-controls="sidebar"
        aria-expanded={expanded}
        aria-label={expanded ? 'Collapse navigation' : 'Open navigation'}
        title={expanded ? 'Collapse navigation' : 'Open navigation'}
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
