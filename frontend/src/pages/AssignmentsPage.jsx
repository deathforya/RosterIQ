import { Navigate } from 'react-router-dom'
import Directory from '../components/Directory.jsx'
import { useAuth } from '../hooks/useAuth.js'

export default function AssignmentsPage() {
  const { user } = useAuth()
  if (user?.role === 'POD_LEAD') return <Navigate to="/overview" replace />
  return <Directory kind="assignments" />
}
