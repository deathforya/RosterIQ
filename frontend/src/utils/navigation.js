import {
  Boxes,
  Building2,
  CalendarDays,
  CalendarRange,
  ClipboardList,
  GitBranch,
  LayoutDashboard,
  Settings,
  SlidersHorizontal,
  Users,
} from 'lucide-react'

export const navigation = [
  { group: 'Workspace', label: 'Overview', path: '/overview', icon: LayoutDashboard },
  { group: 'Workspace', label: 'Roster', path: '/roster', icon: CalendarRange },
  { group: 'Management', label: 'Employees', path: '/employees', icon: Users },
  { group: 'Management', label: 'Assignments', path: '/assignments', icon: ClipboardList, roles: ['ADMIN', 'OPERATIONS_MANAGER'] },
  { group: 'Management', label: 'Brands', path: '/brands', icon: Building2 },
  { group: 'Management', label: 'Processes', path: '/processes', icon: GitBranch },
  { group: 'Management', label: 'Pods', path: '/pods', icon: Boxes },
  { group: 'Management', label: 'Leaves & Holidays', path: '/leaves-holidays', icon: CalendarDays },
  { group: 'Management', label: 'Scheduling rules', path: '/scheduling-rules', icon: SlidersHorizontal, roles: ['ADMIN', 'OPERATIONS_MANAGER'] },
  { group: 'Account', label: 'Settings', path: '/settings', icon: Settings },
]
