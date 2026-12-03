import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { leaveService } from '../services/domainServices.js'
import { schemas } from '../services/catalogs.js'
import { useAuth } from '../hooks/useAuth.js'
import { label } from '../utils/format.js'
import { Button, Header, Pager, Result, Status, Table } from '../components/Workspace.jsx'
import { Confirm, RecordEditor } from '../components/RecordEditor.jsx'
import Directory from '../components/Directory.jsx'

function Leaves() {
  const { user } = useAuth()
  const lead = user?.role === 'POD_LEAD'
  const queryClient = useQueryClient()

  const [page, setPage] = useState(0)
  const [status, setStatus] = useState('')
  const [modal, setModal] = useState(null)
  const [employee, setEmployee] = useState(user?.employeeId || '')

  const params = { status: status || undefined, page, size: 15, sort: 'startDate,desc' }
  const query = useQuery({
    queryKey: ['leaves', 'requests', params, lead, employee],
    queryFn: () => (lead ? leaveService.byEmployee(employee, params) : leaveService.list(params)),
    enabled: !lead || !!employee,
  })

  const done = () => {
    queryClient.invalidateQueries({ queryKey: ['leaves'] })
    queryClient.invalidateQueries({ queryKey: ['rosterReview'] })
    queryClient.invalidateQueries({ queryKey: ['employeeDetail'] })
    setModal(null)
  }

  const actionsFor = (row) => [
    ...(row.status === 'PENDING' && user?.employeeId !== row.employeeId && (!lead || user?.employeeId)
      ? ['approve', 'reject'] : []),
    ...(['PENDING', 'APPROVED'].includes(row.status) ? ['cancel'] : []),
  ]

  return (
    <>
      <Header title="Leave requests" description="Review absences and track employee leave decisions.">
        <Button variant="primary" onClick={() => setModal({ action: 'new' })}>
          <Plus size={16} aria-hidden="true" /> Request leave
        </Button>
      </Header>

      <section className="panel">
        <div className="toolbar">
          <select aria-label="Leave status" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0) }}>
            <option value="">All statuses</option>
            {['PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'].map((value) => (
              <option key={value} value={value}>{label(value)}</option>
            ))}
          </select>
          {lead && (
            <input
              aria-label="Employee ID in your pod"
              placeholder="Employee ID in your pod"
              value={employee}
              onChange={(event) => { setEmployee(event.target.value); setPage(0) }}
            />
          )}
        </div>

        {lead && !employee ? (
          <p className="empty">Enter an employee ID in your pod to view requests.</p>
        ) : (
          <Result query={query}>
            <Table
              ariaLabel="Leave requests"
              columns={['Employee', 'Leave type', 'Dates', 'Status', 'Actions']}
              rows={query.data?.content || []}
              empty="No matching leave requests"
              render={(row) => [
                <span key="employee">{row.employeeName}</span>,
                <span key="type">{label(row.leaveType)}</span>,
                <span key="dates">{row.startDate} – {row.endDate}</span>,
                <Status key="status" value={row.status} />,
                <div className="actions" key="actions">
                  {actionsFor(row).map((action) => (
                    <button key={action} type="button" className="link" onClick={() => setModal({ action, row })}>
                      {label(action)}
                    </button>
                  ))}
                </div>,
              ]}
            />
            <Pager page={page} onChange={setPage} data={query.data} />
          </Result>
        )}
      </section>

      {modal?.action === 'new' && (
        <RecordEditor
          title="Request leave"
          action="Submit request"
          fields={schemas.leaves.fields.map((field) => (lead && field[0] === 'employeeId'
            ? ['employeeId', 'Employee ID in your pod']
            : field))}
          record={lead ? { employeeId: employee } : {}}
          save={leaveService.create}
          onClose={() => setModal(null)}
          onSaved={done}
        />
      )}

      {modal && modal.action !== 'new' && (
        <Confirm
          title={`${label(modal.action)} leave request?`}
          description={`${modal.row.employeeName} · ${modal.row.startDate} – ${modal.row.endDate}`}
          action={label(modal.action)}
          save={() => leaveService[modal.action](modal.row.id)}
          onClose={() => setModal(null)}
          onSaved={done}
        />
      )}
    </>
  )
}

export default function LeavesHolidaysPage() {
  const [params, setParams] = useSearchParams()
  const holiday = params.get('tab') === 'holidays'

  return (
    <>
      <div className="tabs" role="tablist" aria-label="Leave and holiday sections">
        {['Leave requests', 'Holidays'].map((tab, index) => (
          <button
            key={tab}
            type="button"
            role="tab"
            aria-selected={holiday === Boolean(index)}
            onClick={() => setParams(index ? { tab: 'holidays' } : {})}
          >
            {tab}
          </button>
        ))}
      </div>
      {holiday ? <Directory kind="holidays" /> : <Leaves />}
    </>
  )
}
