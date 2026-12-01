import {
  Boxes,
  Building2,
  CalendarDays,
  CalendarRange,
  GitBranch,
  LayoutDashboard,
  Settings,
  Users,
} from 'lucide-react'

export const navigation = [
  { label: 'Overview', path: '/overview', icon: LayoutDashboard },
  { label: 'Roster', path: '/roster', icon: CalendarRange },
  { label: 'Employees', path: '/employees', icon: Users },
  { label: 'Brands', path: '/brands', icon: Building2 },
  { label: 'Processes', path: '/processes', icon: GitBranch },
  { label: 'Pods', path: '/pods', icon: Boxes },
  { label: 'Leaves & Holidays', path: '/leaves-holidays', icon: CalendarDays },
  { label: 'Settings', path: '/settings', icon: Settings },
]
