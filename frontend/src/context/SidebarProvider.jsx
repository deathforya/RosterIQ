import { useMemo, useState } from 'react'
import { SidebarContext } from './sidebarContext.js'

export function SidebarProvider({ children }) {
  const [isOpen, setIsOpen] = useState(false)

  const value = useMemo(
    () => ({
      isOpen,
      open: () => setIsOpen(true),
      close: () => setIsOpen(false),
      toggle: () => setIsOpen((current) => !current),
    }),
    [isOpen],
  )

  return <SidebarContext.Provider value={value}>{children}</SidebarContext.Provider>
}
