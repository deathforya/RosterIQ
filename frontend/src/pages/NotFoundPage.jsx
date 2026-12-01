import { Link } from 'react-router-dom'
import { Header } from '../components/Workspace.jsx'

export default function NotFoundPage() {
  return (
    <>
      <Header title="Page not found" description="This address does not match a workspace page." />
      <section className="panel">
        <div className="empty">
          <strong>Check the address or return to your workspace.</strong>
          <p>The page you requested may have moved or may not exist.</p>
          <Link className="btn btn-primary" to="/overview">Return to overview</Link>
        </div>
      </section>
    </>
  )
}
