import { useEffect, useState } from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import { AlertCircle, X } from 'lucide-react'
import Sidebar from '../components/layout/Sidebar'
import Topbar from '../components/layout/Topbar'
import { useSidebar } from '../hooks/useSidebar.js'
import { navigation } from '../utils/navigation.js'

function ToastHost() {
  const [message, setMessage] = useState(() => localStorage.getItem('rosteriq_authError') || '')
  const [visible, setVisible] = useState(Boolean(message))

  useEffect(() => {
    const onToast = (event) => {
      localStorage.removeItem('rosteriq_authError')
      setMessage(event.detail || '')
      setVisible(Boolean(event.detail))
    }
    window.addEventListener('rosteriq:toast', onToast)
    return () => window.removeEventListener('rosteriq:toast', onToast)
  }, [])

  useEffect(() => {
    if (!message) return undefined
    localStorage.removeItem('rosteriq_authError')
    const timer = window.setTimeout(() => setVisible(false), 6000)
    return () => window.clearTimeout(timer)
  }, [message])

  if (!visible || !message) return null

  return (
    <div className="toast" role="status">
      <AlertCircle size={17} aria-hidden="true" />
      <span>{message}</span>
      <button type="button" className="icon-btn" aria-label="Dismiss notification" title="Dismiss" onClick={() => setVisible(false)}>
        <X size={16} />
      </button>
    </div>
  )
}

export default function AppLayout() {
  const { isOpen, collapsed, close } = useSidebar()
  const { pathname } = useLocation()
  const title = navigation.find((item) => item.path === pathname)?.label || 'Page not found'

  useEffect(() => {
    document.title = `${title} · RosterIQ`
  }, [title])

  useEffect(() => {
    if (!isOpen) return undefined
    const opener = document.activeElement
    const first = document.querySelector('#sidebar button')
    first?.focus()

    function onKeyDown(event) {
      if (event.key === 'Escape') close()
      if (event.key === 'Tab') {
        const elements = document.querySelectorAll('#sidebar button, #sidebar a')
        const last = elements[elements.length - 1]
        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault()
          last?.focus()
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault()
          first?.focus()
        }
      }
    }

    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
      opener?.focus()
    }
  }, [isOpen, close])

  return (
    <div className="shell">
      <a href="#main" className="skip">Skip to content</a>
      <Sidebar />
      {isOpen && <button tabIndex={-1} className="scrim" aria-label="Close navigation" onClick={close} />}
      <div className={`work ${collapsed ? 'collapsed' : ''}`.trim()}>
        <Topbar title={title} />
        <main id="main" tabIndex={-1}><Outlet /></main>
      </div>
      <ToastHost />
    </div>
  )
}
