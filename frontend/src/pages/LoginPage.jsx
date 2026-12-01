import { useEffect, useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { CalendarDays, Eye, EyeOff, LockKeyhole, Mail } from 'lucide-react'
import { useAuth } from '../hooks/useAuth.js'
import { Brand, Button, Failure, Field } from '../components/Workspace.jsx'
import { TODAY } from '../utils/format.js'

function MonthCalendar({ date }) {
  const year = date.getFullYear()
  const month = date.getMonth()
  const offset = (new Date(year, month, 1).getDay() + 6) % 7
  const days = new Date(year, month + 1, 0).getDate()

  return (
    <section className="month-sheet" aria-label="Current month">
      <header>
        <CalendarDays size={18} aria-hidden="true" />
        <strong>{date.toLocaleDateString(undefined, { month: 'long', year: 'numeric' })}</strong>
      </header>
      <div className="month-grid">
        {['Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa', 'Su'].map((day) => <small key={day}>{day}</small>)}
        {Array.from({ length: offset }, (_, index) => <span key={`blank-${index}`} />)}
        {Array.from({ length: days }, (_, index) => (
          <span key={index} className={index + 1 === date.getDate() ? 'today' : ''}>{index + 1}</span>
        ))}
      </div>
      <footer>
        <i aria-hidden="true" />
        Today · {date.toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'short' })}
      </footer>
    </section>
  )
}

export default function LoginPage() {
  const { login, isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const today = TODAY
  const [visible, setVisible] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    document.title = 'Sign in · RosterIQ'
  }, [])

  async function submit(event) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    setBusy(true)
    setError(null)

    try {
      await login({
        username: String(data.get('username') || '').trim(),
        password: String(data.get('password') || ''),
      })
      navigate(location.state?.from || '/overview', { replace: true })
    } catch (caught) {
      setError(caught)
    } finally {
      setBusy(false)
    }
  }

  if (isAuthenticated) {
    return <Navigate to={location.state?.from || '/overview'} replace />
  }

  return (
    <div className="login">
      <section className="login-intro">
        <Brand />
        <div className="intro-body">
          <h2>Workforce planning, made clear.</h2>
          <p>Coordinate monthly rosters, team coverage and time off in one workspace.</p>
          <MonthCalendar date={today} />
        </div>
        <p className="intro-foot">RosterIQ · Operations workspace</p>
      </section>

      <main className="login-main">
        <div className="login-form">
          <span className="login-lock"><LockKeyhole size={22} aria-hidden="true" /></span>
          <h1>Sign in to RosterIQ</h1>
          <p>Enter your work account details to continue.</p>

          <form onSubmit={submit}>
            <Field title="Work email">
              <span className="input-icon">
                <Mail size={17} aria-hidden="true" />
                <input
                  type="email"
                  required
                  name="username"
                  autoComplete="username"
                  placeholder="you@company.com"
                />
              </span>
            </Field>

            <Field title="Password">
              <span className="input-icon">
                <LockKeyhole size={17} aria-hidden="true" />
                <input
                  type={visible ? 'text' : 'password'}
                  required
                  name="password"
                  autoComplete="current-password"
                  placeholder="Enter your password"
                />
                <button
                  type="button"
                  aria-label={visible ? 'Hide password' : 'Show password'}
                  title={visible ? 'Hide password' : 'Show password'}
                  aria-pressed={visible}
                  onClick={() => setVisible((current) => !current)}
                >
                  {visible ? <EyeOff size={17} aria-hidden="true" /> : <Eye size={17} aria-hidden="true" />}
                </button>
              </span>
            </Field>

            {error && <Failure error={error} />}
            <Button type="submit" variant="primary" busy={busy} disabled={busy}>
              {busy ? 'Signing in…' : 'Sign in'}
            </Button>
          </form>
        </div>
      </main>
    </div>
  )
}
