import { NavLink } from 'react-router-dom'
import { X } from 'lucide-react'
import { navigation } from '../../utils/navigation.js'
import { useAuth } from '../../hooks/useAuth.js'
import { useSidebar } from '../../hooks/useSidebar.js'
import { useMediaQuery } from '../../hooks/useMediaQuery.js'
import { Brand } from '../Workspace.jsx'

export default function Sidebar() {
  const { isOpen, collapsed, close, toggleCollapsed } = useSidebar()
  const desktop = useMediaQuery('(min-width: 921px)')
  const { user } = useAuth()
  const expanded = desktop ? !collapsed : isOpen
  const actionLabel = desktop ? 'Collapse navigation' : 'Close navigation'

  const groups = [...navigation
    .filter((item) => !item.roles || item.roles.includes(user?.role))
    .reduce((map, item) => {
      if (!map.has(item.group)) map.set(item.group, [])
      map.get(item.group).push(item)
      return map
    }, new Map())]

  function handleClose(event) {
    event.stopPropagation()
    if (desktop) toggleCollapsed()
    else close()
  }

  function handleNavigate() {
    if (!desktop) close()
  }

  return (
    <aside
      id="sidebar"
      className={`sidebar ${isOpen ? 'open' : ''} ${collapsed ? 'collapsed' : ''}`.trim()}
      onClick={(event) => event.stopPropagation()}
    >
      <div className="side-brand">
        <Brand />
        <button
          type="button"
          className="icon-btn sidebar-close"
          aria-controls="sidebar"
          aria-expanded={expanded}
          aria-label={actionLabel}
          title={actionLabel}
          onClick={handleClose}
        >
          <X size={18} />
        </button>
      </div>

      <nav aria-label="Main navigation">
        {groups.map(([group, items]) => (
          <section key={group}>
            <h2>{group}</h2>
            {items.map(({ label, path, icon: Icon }) => (
              <NavLink key={path} onClick={handleNavigate} to={path} title={label}>
                <Icon size={17} aria-hidden="true" />
                <span className="nav-label">{label}</span>
              </NavLink>
            ))}
          </section>
        ))}
      </nav>
    </aside>
  )
}
