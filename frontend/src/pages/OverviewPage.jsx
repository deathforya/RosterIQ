import { useQueries } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { CalendarDays, CalendarRange, ClipboardList, Users } from 'lucide-react'
import { useAuth } from '../hooks/useAuth.js'
import { employeeService, holidayService, leaveService, rosterService } from '../services/domainServices.js'
import { period, TODAY, todayIso } from '../utils/format.js'
import { Empty, Failure, Header, Result, Status, Table } from '../components/Workspace.jsx'

export default function OverviewPage() {
  const { user } = useAuth()
  const lead = user?.role === 'POD_LEAD'
  const today = TODAY
  const date = todayIso(today)

  const [employees, rosters, leaves, holidays] = useQueries({
    queries: [
      {
        queryKey: ['employees', 'overview'],
        queryFn: () => employeeService.list({ size: 1 }),
        enabled: !lead,
      },
      {
        queryKey: ['rosters', 'recent'],
        queryFn: () => rosterService.list({ size: 5, sort: 'generatedAt,desc' }),
      },
      {
        queryKey: ['leaves', 'overview', user?.employeeId, lead],
        queryFn: () => (lead
          ? leaveService.byEmployee(user.employeeId, { size: 1, status: 'PENDING' })
          : leaveService.list({ size: 1, status: 'PENDING' })),
        enabled: !lead || !!user?.employeeId,
      },
      {
        queryKey: ['holidays', 'upcoming', date],
        queryFn: () => holidayService.list({ fromDate: date, size: 4, sort: 'date,asc' }),
      },
    ],
  })

  const metrics = [
    ...(!lead ? [['Employees', employees, Users, '/employees']] : []),
    ['Total rosters', rosters, CalendarRange, '/roster'],
    ...(!lead || user?.employeeId
      ? [[lead ? 'My pending leave' : 'Pending leave', leaves, ClipboardList, '/leaves-holidays']]
      : []),
  ]

  return (
    <>
      <Header title="Operations overview" description="Your workforce, roster activity and upcoming holidays.">
        <span className="date-chip">
          <CalendarDays size={15} aria-hidden="true" />
          {today.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' })}
        </span>
      </Header>

      <div className="metrics">
        {metrics.map(([title, query, Icon, path]) => (
          <section className="metric" key={title}>
            <div className="metric-top">
              <span className="metric-icon"><Icon size={17} aria-hidden="true" /></span>
              <span>{title}</span>
            </div>
            {query.isError ? (
              <Failure error={query.error} retry={() => query.refetch()} />
            ) : (
              <Link to={path} className="metric-value" aria-label={`View ${title}`}>
                {query.isPending ? '…' : query.data?.totalElements ?? 0}
              </Link>
            )}
          </section>
        ))}
      </div>

      <div className="overview-columns">
        <section className="panel">
          <header className="panel-title">
            <div>
              <h2>Recent rosters</h2>
              <p>Latest generated schedules</p>
            </div>
            <Link to="/roster" className="link">View all</Link>
          </header>
          <Result query={rosters}>
            <Table
              ariaLabel="Recent rosters"
              columns={['Roster period', 'Scope', 'Status', 'Entries']}
              rows={rosters.data?.content || []}
              empty="No rosters generated yet"
              render={(roster) => [
                <Link key="period" className="link" to={`/roster?month=${roster.month}&year=${roster.year}&id=${roster.id}`}>
                  {period(roster)}
                </Link>,
                <span key="scope">{[roster.brandName, roster.podName].filter(Boolean).join(' · ') || 'Company'}</span>,
                <Status key="status" value={roster.status} />,
                <span key="entries">{roster.totalEntries ?? 0}</span>,
              ]}
            />
          </Result>
        </section>

        <section className="panel">
          <header className="panel-title">
            <div>
              <h2>Upcoming holidays</h2>
              <p>Regional and company calendar</p>
            </div>
            <CalendarDays size={18} aria-hidden="true" />
          </header>
          <Result query={holidays}>
            {holidays.data?.content?.length ? (
              <div className="holiday-list">
                {holidays.data.content.map((holiday) => {
                  const [, month, day] = String(holiday.date).split('-')
                  const monthName = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'][Number(month) - 1]
                  return (
                    <div className="holiday-row" key={holiday.id}>
                      <div className="day-tile">
                        <small>{monthName}</small>
                        <b>{day}</b>
                      </div>
                      <div>
                        <strong>{holiday.name}</strong>
                        <small>{holiday.region || 'All regions'}</small>
                      </div>
                    </div>
                  )
                })}
              </div>
            ) : (
              <Empty title="No upcoming holidays" />
            )}
          </Result>
          <footer className="panel-foot">
            <Link className="link" to="/leaves-holidays?tab=holidays">Open holiday calendar</Link>
          </footer>
        </section>
      </div>
    </>
  )
}
