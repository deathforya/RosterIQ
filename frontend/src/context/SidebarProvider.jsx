import { useMemo, useState } from 'react'
import { SidebarContext } from './sidebarContext.js'

export function SidebarProvider({ children }) {
  const [isOpen, setIsOpen] = useState(false)
  const [collapsed, setCollapsed] = useState(false)

  const value = useMemo(
    () => ({
      isOpen,
      collapsed,
      open: () => setIsOpen(true),
      close: () => setIsOpen(false),
      toggle: () => setIsOpen((current) => !current),
      toggleCollapsed: () => setCollapsed((current) => !current),
    }),
    [isOpen, collapsed],
  )

  return <SidebarContext.Provider value={value}>{children}</SidebarContext.Provider>
}
