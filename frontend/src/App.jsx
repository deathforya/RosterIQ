import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './layouts/AppLayout.jsx'
import { ProtectedRoute } from './components/ProtectedRoute.jsx'
import LoginPage from './pages/LoginPage.jsx'
import OverviewPage from './pages/OverviewPage.jsx'
import RosterPage from './pages/RosterPage.jsx'
import EmployeesPage from './pages/EmployeesPage.jsx'
import AssignmentsPage from './pages/AssignmentsPage.jsx'
import BrandsPage from './pages/BrandsPage.jsx'
import ProcessesPage from './pages/ProcessesPage.jsx'
import PodsPage from './pages/PodsPage.jsx'
import LeavesHolidaysPage from './pages/LeavesHolidaysPage.jsx'
import SettingsPage from './pages/SettingsPage.jsx'
import SchedulingRulesPage from './pages/SchedulingRulesPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'

function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<Navigate to="/overview" replace />} />
          <Route path="/overview" element={<OverviewPage />} />
          <Route path="/roster" element={<RosterPage />} />
          <Route path="/employees" element={<EmployeesPage />} />
          <Route path="/assignments" element={<AssignmentsPage />} />
          <Route path="/brands" element={<BrandsPage />} />
          <Route path="/processes" element={<ProcessesPage />} />
          <Route path="/pods" element={<PodsPage />} />
          <Route path="/leaves-holidays" element={<LeavesHolidaysPage />} />
          <Route path="/scheduling-rules" element={<SchedulingRulesPage />} />
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  )
}

export default App
