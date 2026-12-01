import { useEffect, useState } from 'react'
import { LogOut, Moon, Sun } from 'lucide-react'
import { useAuth } from '../hooks/useAuth.js'
import { useHealth } from '../hooks/useHealth.js'
import { label } from '../utils/format.js'
import { Button, Detail, Header, Result, Status } from '../components/Workspace.jsx'

export default function SettingsPage() {
  const { user, logout } = useAuth()
  const health = useHealth()
  const [theme, setTheme] = useState(() => document.documentElement.dataset.theme || 'light')

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('rosteriq_theme', theme)
  }, [theme])

  return (
    <>
      <Header title="Settings" description="Your account, access and service connection." />

      <section className="panel">
        <div className="panel-title">
          <div>
            <h2>Appearance</h2>
            <p>Choose the workspace theme.</p>
          </div>
        </div>
        <footer className="panel-foot">
          <div className="theme-switch" role="group" aria-label="Color theme">
            <button
              type="button"
              className={`theme-option ${theme === 'light' ? 'selected' : ''}`}
              aria-pressed={theme === 'light'}
              onClick={() => setTheme('light')}
            >
              <Sun size={15} aria-hidden="true" /> Light
            </button>
            <button
              type="button"
              className={`theme-option ${theme === 'dark' ? 'selected' : ''}`}
              aria-pressed={theme === 'dark'}
              onClick={() => setTheme('dark')}
            >
              <Moon size={15} aria-hidden="true" /> Dark
            </button>
          </div>
        </footer>
      </section>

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
