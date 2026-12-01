import { LogOut } from 'lucide-react'
import { useAuth } from '../hooks/useAuth.js'
import { useHealth } from '../hooks/useHealth.js'
import { label } from '../utils/format.js'
import { Button, Detail, Header, Result, Status } from '../components/Workspace.jsx'

export default function SettingsPage() {
  const { user, logout } = useAuth()
  const health = useHealth()

  return (
    <>
      <Header title="Settings" description="Your account, access and service connection." />

      <section className="panel">
        <div className="panel-title">
          <div>
            <h2>Account details</h2>
            <p>Information linked to your RosterIQ sign-in.</p>
          </div>
        </div>
        <Detail
          pairs={[
            ['Work email', user?.username],
            ['Role', label(user?.role)],
            ['Linked employee', user?.employeeId || 'No employee linked'],
          ]}
        />
        <footer className="panel-foot">
          <Button onClick={logout}>
            <LogOut size={15} aria-hidden="true" /> Sign out
          </Button>
        </footer>
      </section>

      <section className="panel">
        <div className="panel-title">
          <div>
            <h2>Service connection</h2>
            <p>Live status of the backend API.</p>
          </div>
        </div>
        <Result query={health}>
          <Detail
            pairs={[
              ['Application', health.data?.application],
              ['Backend status', <Status key="health-status" value={health.data?.status} />],
            ]}
          />
        </Result>
      </section>
    </>
  )
}
