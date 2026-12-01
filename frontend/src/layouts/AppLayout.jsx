import { Outlet, useLocation } from 'react-router-dom'
import { useSidebar } from '../hooks/useSidebar.js'
import Sidebar from '../components/layout/Sidebar.jsx'
import Topbar from '../components/layout/Topbar.jsx'
import { navigation } from '../utils/navigation.js'

export default function AppLayout() {
  const { isOpen, close } = useSidebar()
  const { pathname } = useLocation()
  const currentPage = navigation.find((item) => item.path === pathname)

  return (
    <div className="min-h-screen bg-[#f6f7f9]">
      <Sidebar />

      {isOpen && (
        <button
          type="button"
          aria-label="Close navigation"
          className="fixed inset-0 z-30 bg-slate-900/30 lg:hidden"
          onClick={close}
        />
      )}

      <div className="lg:pl-[264px]">
        <Topbar title={currentPage?.label ?? 'Not found'} />
        <main className="mx-auto w-full max-w-[1400px] px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
