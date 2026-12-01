import { NavLink } from 'react-router-dom'
import { X } from 'lucide-react'
import { navigation } from '../../utils/navigation.js'
import { useSidebar } from '../../hooks/useSidebar.js'
import { Brand } from '../Workspace.jsx'

const groups = [
  ['Workspace', navigation.slice(0, 2)],
  ['Management', navigation.slice(2, 7)],
  ['Account', navigation.slice(7)],
]

export default function Sidebar() {
  const { isOpen, collapsed, close } = useSidebar()

  return (
    <aside id="sidebar" className={`sidebar ${isOpen ? 'open' : ''} ${collapsed ? 'collapsed' : ''}`.trim()}>
      <div className="side-brand">
        <Brand />
        <button className="icon-btn mobile" aria-label="Close navigation" title="Close navigation" onClick={close}>
          <X size={18} />
        </button>
      </div>

      <nav aria-label="Main navigation">
        {groups.map(([group, items]) => (
          <section key={group}>
            <h2>{group}</h2>
            {items.map(({ label, path, icon: Icon }) => (
              <NavLink key={path} onClick={close} to={path} title={label}>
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
