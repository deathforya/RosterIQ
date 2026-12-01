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
  const { isOpen, close } = useSidebar()

  return (
    <aside id="sidebar" className={`sidebar ${isOpen ? 'open' : ''}`}>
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
              <NavLink key={path} onClick={close} to={path}>
                <Icon size={17} aria-hidden="true" />
                {label}
              </NavLink>
            ))}
          </section>
        ))}
      </nav>
    </aside>
  )
}
