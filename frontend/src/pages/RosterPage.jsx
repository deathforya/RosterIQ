import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, CheckCircle2, Filter, Plus } from 'lucide-react'
import { useAuth } from '../hooks/useAuth.js'
import {
  assignmentService,
  availabilityService,
  brandService,
  employeeService,
  leaveService,
  podService,
  processService,
  rosterService,
  weeklyOffService,
} from '../services/domainServices.js'
import { CURRENT_MONTH, CURRENT_YEAR, label, period } from '../utils/format.js'
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  Detail,
  Empty,
  Failure,
  Field,
  Header,
  Loading,
  Result,
  Select,
  Status,
} from '../components/Workspace.jsx'
import { RecordEditor } from '../components/RecordEditor.jsx'

const monthNames = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
const views = ['company', 'pod', 'brand', 'process', 'employee']
const entryFields = [
  ['employeeId', 'Employee', 'employees'],
  ['brandId', 'Brand', 'brands'],
  ['processId', 'Process', 'processes'],
  ['scheduledDate', 'Scheduled date', 'date'],
]

export default function RosterPage() {
  const [params, setParams] = useSearchParams()
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const canManage = user?.role === 'ADMIN' || user?.role === 'OPERATIONS_MANAGER'

  const [view, setView] = useState('company')
  const [year, setYear] = useState(() => Number(params.get('year')) || CURRENT_YEAR)
  const [month, setMonth] = useState(() => Number(params.get('month')) || CURRENT_MONTH)
  const [brandId, setBrandId] = useState('')
  const [podId, setPodId] = useState('')
  const [processId, setProcessId] = useState('')
  const [employeeId, setEmployeeId] = useState('')
  const [selectedRosterId, setSelectedRosterId] = useState(params.get('id') || null)
  const [entryDialog, setEntryDialog] = useState(null)
  const [removing, setRemoving] = useState(false)

  useEffect(() => {
    setParams((current) => {
      const next = new URLSearchParams(current)
      next.set('month', String(month))
      next.set('year', String(year))
      if (selectedRosterId) next.set('id', selectedRosterId)
      else next.delete('id')
      return next
    }, { replace: true })
  }, [month, year, selectedRosterId, setParams])

  const brands = useQuery({ queryKey: ['brands'], queryFn: () => brandService.list({ size: 100 }) })
  const pods = useQuery({ queryKey: ['pods'], queryFn: () => podService.list({ size: 100 }), enabled: canManage })
  const processes = useQuery({ queryKey: ['processes'], queryFn: () => processService.list({ size: 100 }) })
  const employees = useQuery({ queryKey: ['employees'], queryFn: () => employeeService.list({ size: 200 }), enabled: canManage })

  const listParams = {
    month,
    year,
    brandId: view === 'brand' ? brandId || undefined : undefined,
    podId: view === 'pod' ? podId || undefined : undefined,
    size: 50,
  }
  const rosters = useQuery({ queryKey: ['rosters', listParams], queryFn: () => rosterService.list(listParams) })
  const activeRoster = rosters.data?.content?.find((roster) => roster.id === selectedRosterId) || rosters.data?.content?.[0]
  const rosterId = activeRoster?.id

  const entries = useQuery({
    queryKey: ['rosterEntries', rosterId],
    queryFn: () => rosterService.entries(rosterId, { size: 500 }),
    enabled: Boolean(rosterId),
  })
  const conflicts = useQuery({
    queryKey: ['rosterConflicts', rosterId],
    queryFn: () => rosterService.conflicts(rosterId),
    enabled: Boolean(rosterId),
  })

  const invalidateRoster = (id = rosterId) => {
    queryClient.invalidateQueries({ queryKey: ['rosters'] })
    queryClient.invalidateQueries({ queryKey: ['rosterEntries', id] })
    queryClient.invalidateQueries({ queryKey: ['rosterConflicts', id] })
  }

  const generate = useMutation({
    mutationFn: () => rosterService.generate({
      month,
      year,
      brandId: view === 'brand' ? brandId || null : null,
      podId: view === 'pod' ? podId || null : null,
      region: 'IN',
    }),
    onSuccess: (data) => {
      setSelectedRosterId(data.rosterId)
      invalidateRoster(data.rosterId)
    },
  })

  const validate = useMutation({
    mutationFn: () => rosterService.validate(rosterId),
    onSuccess: () => invalidateRoster(),
  })

  const calendarDays = useMemo(() => {
    const count = new Date(year, month, 0).getDate()
    return Array.from({ length: count }, (_, index) => {
      const day = index + 1
      const date = new Date(year, month - 1, day)
      return {
        day,
        key: `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`,
        weekend: date.getDay() === 0 || date.getDay() === 6,
      }
    })
  }, [year, month])

  const filteredEntries = useMemo(() => {
    let list = entries.data?.content || []
    if (view === 'process' && processId) list = list.filter((entry) => entry.processId === processId)
    if (view === 'employee' && employeeId) list = list.filter((entry) => entry.employeeId === employeeId)
    if (view === 'brand' && brandId) list = list.filter((entry) => entry.brandId === brandId)
    if (view === 'pod' && podId && employees.data) {
      const podOf = new Map((employees.data.content || []).map((employee) => [employee.id, employee.podId]))
      list = list.filter((entry) => podOf.get(entry.employeeId) === podId)
    }
    return list
  }, [entries.data, view, processId, employeeId, brandId, podId, employees.data])

  const employeeRows = useMemo(() => {
    const rows = new Map()
    for (const entry of filteredEntries) {
      if (!rows.has(entry.employeeId)) {
        rows.set(entry.employeeId, { id: entry.employeeId, name: entry.employeeName, cells: {} })
      }
      rows.get(entry.employeeId).cells[entry.scheduledDate] = entry
    }
    return [...rows.values()]
  }, [filteredEntries])

  const employeeDetail = useQuery({
    queryKey: ['employeeDetail', employeeId],
    enabled: view === 'employee' && Boolean(employeeId),
    queryFn: async () => {
      const [employee, assignments, offs, leaves, availability] = await Promise.all([
        employeeService.get(employeeId),
        assignmentService.byEmployee(employeeId).catch(() => ({ content: [] })),
        weeklyOffService.byEmployee(employeeId).catch(() => ({ content: [] })),
        leaveService.byEmployee(employeeId).catch(() => ({ content: [] })),
        availabilityService.byEmployee(employeeId).catch(() => ({ content: [] })),
      ])
      return { employee, assignments, offs, leaves, availability }
    },
  })

  const hasConflicts = Boolean(conflicts.data?.length)

  return (
    <>
      <Header
        title="Roster management"
        description="Generate, review and validate workforce coverage by month and scope."
      >
        {canManage && (
          <Button variant="primary" busy={generate.isPending} onClick={() => generate.mutate()}>
            Generate roster
          </Button>
        )}
      </Header>

      {(generate.isError || validate.isError) && (
        <Failure error={generate.error || validate.error} />
      )}

      <section className="panel">
        <div className="panel-title">
          <div>
            <h2>Planning controls</h2>
            <p>Choose a period, view and scope before reviewing assignments.</p>
          </div>
        </div>

        <div className="roster-controls">
          <Field title="View">
            <Select value={view} onChange={(event) => setView(event.target.value)} aria-label="Roster view">
              {views.map((name) => <option key={name} value={name}>{label(name)}</option>)}
            </Select>
          </Field>

          <Field title="Month">
            <Select value={month} onChange={(event) => setMonth(Number(event.target.value))} aria-label="Month">
              {monthNames.map((name, index) => <option key={name} value={index + 1}>{name}</option>)}
            </Select>
          </Field>

          <Field title="Year">
            <input
              className="input year-input"
              type="number"
              min="2000"
              max="2100"
              value={year}
              onChange={(event) => setYear(Number(event.target.value) || CURRENT_YEAR)}
              aria-label="Year"
            />
          </Field>

          {view === 'brand' && (
            <Field title="Brand">
              <Select value={brandId} onChange={(event) => setBrandId(event.target.value)} aria-label="Brand">
                <option value="">All brands</option>
                {(brands.data?.content || []).map((brand) => <option key={brand.id} value={brand.id}>{brand.name}</option>)}
              </Select>
            </Field>
          )}
          {view === 'pod' && (
            <Field title="Pod">
              <Select value={podId} onChange={(event) => setPodId(event.target.value)} aria-label="Pod">
                <option value="">All pods</option>
                {(pods.data?.content || []).map((pod) => <option key={pod.id} value={pod.id}>{pod.name}</option>)}
              </Select>
            </Field>
          )}
          {view === 'process' && (
            <Field title="Process">
              <Select value={processId} onChange={(event) => setProcessId(event.target.value)} aria-label="Process">
                <option value="">All processes</option>
                {(processes.data?.content || []).map((process) => <option key={process.id} value={process.id}>{process.name}</option>)}
              </Select>
            </Field>
          )}
          {view === 'employee' && (
            <Field title="Employee">
              <Select value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} aria-label="Employee">
                <option value="">All employees</option>
                {(employees.data?.content || []).map((employee) => (
                  <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>
                ))}
              </Select>
            </Field>
          )}

          {canManage && activeRoster && (
            <div className="control-action">
              <Button busy={validate.isPending} onClick={() => validate.mutate()}>
                {validate.isPending ? 'Validating…' : 'Validate roster'}
              </Button>
            </div>
          )}
        </div>

        {(brands.isError || pods.isError || processes.isError || employees.isError) && (
          <Failure error={brands.error || pods.error || processes.error || employees.error} />
        )}
      </section>

      <Result query={rosters}>
        {rosters.data?.content?.length ? (
          <>
            {rosters.data.content.length > 1 && (
              <div className="roster-list" aria-label="Generated rosters">
                {rosters.data.content.map((roster) => (
                  <button
                    key={roster.id}
                    type="button"
                    className={`roster-tab ${roster.id === rosterId ? 'selected' : ''}`}
                    onClick={() => setSelectedRosterId(roster.id)}
                    aria-pressed={roster.id === rosterId}
                  >
                    <span>{roster.brandName || roster.podName || 'Company'}</span>
                    <Status value={roster.status} />
                  </button>
                ))}
              </div>
            )}

            {activeRoster && (
              <div key={`${activeRoster.id}-${activeRoster.status}-${activeRoster.issueCount}`} className="roster-summary">
                <Card className="summary-tile">
                  <span>Period</span>
                  <strong>{period(activeRoster)}</strong>
                </Card>
                <Card className="summary-tile">
                  <span>Status</span>
                  <Status value={activeRoster.status} />
                </Card>
                <Card className="summary-tile">
                  <span>Entries</span>
                  <strong>{activeRoster.totalEntries ?? entries.data?.content?.length ?? 0}</strong>
                </Card>
                <Card className="summary-tile">
                  <span>Uncovered</span>
                  <strong className={activeRoster.uncoveredCount ? 'danger-text' : ''}>{activeRoster.uncoveredCount ?? 0}</strong>
                </Card>
                <Card className="summary-tile">
                  <span>Issues</span>
                  <strong className={activeRoster.issueCount ? 'danger-text' : ''}>{activeRoster.issueCount ?? conflicts.data?.length ?? 0}</strong>
                </Card>
              </div>
            )}

            <div className="roster-layout">
              <section className="panel calendar-panel">
                <div className="panel-title">
                  <div>
                    <h2>{label(view)} schedule</h2>
                    <p>{period(activeRoster)} · {filteredEntries.length} displayed entries</p>
                  </div>
                  <div className="panel-title-actions">
                    {canManage && rosterId && (
                      <Button onClick={() => setEntryDialog({ mode: 'create' })}>
                        <Plus size={15} aria-hidden="true" /> Add entry
                      </Button>
                    )}
                    <Filter size={17} aria-hidden="true" />
                  </div>
                </div>

                {entries.isPending ? (
                  <Loading labelText="Loading roster entries" />
                ) : entries.isError ? (
                  <Failure error={entries.error} retry={() => entries.refetch()} />
                ) : employeeRows.length ? (
                  <div className="calendar-scroll" role="region" aria-label="Roster calendar" tabIndex={0}>
                    <table className="roster-table">
                      <thead>
                        <tr>
                          <th scope="col">Employee</th>
                          {calendarDays.map((day) => (
                            <th scope="col" key={day.key} className={day.weekend ? 'weekend' : ''}>{day.day}</th>
                          ))}
                        </tr>
                      </thead>
                      <tbody>
                        {employeeRows.map((row) => (
                          <tr key={row.id}>
                            <th scope="row">
                              <span className="employee-name" title={row.name}>{row.name}</span>
                            </th>
                            {calendarDays.map((day) => {
                              const entry = row.cells[day.key]
                              return (
                                <td key={day.key} className={day.weekend ? 'weekend' : ''}>
                                  {entry ? (
                                    <button
                                      type="button"
                                      className={`roster-cell ${canManage ? 'editable' : ''}`}
                                      title={canManage
                                        ? `Edit ${entry.brandName} / ${entry.processName} on ${entry.scheduledDate}`
                                        : `${entry.brandName} / ${entry.processName} on ${entry.scheduledDate}`}
                                      disabled={!canManage}
                                      onClick={() => canManage && setEntryDialog({ mode: 'edit', entry })}
                                    >
                                      {String(entry.brandName || '—').slice(0, 3).toUpperCase()}
                                    </button>
                                  ) : canManage ? (
                                    <button
                                      type="button"
                                      className="roster-cell-empty"
                                      title={`Add entry on ${day.key}`}
                                      aria-label={`Add roster entry for ${row.name} on ${day.key}`}
                                      onClick={() => setEntryDialog({ mode: 'create', date: day.key, employeeId: row.id })}
                                    >
                                      ·
                                    </button>
                                  ) : (
                                    <span className="roster-cell-empty" aria-hidden="true">·</span>
                                  )}
                                </td>
                              )
                            })}
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                ) : (
                  <Empty title="No roster entries for this selection" description="Generate a roster or adjust the current filters." />
                )}
              </section>

              <aside className="roster-aside">
                <section
                  key={`conflicts-${conflicts.dataUpdatedAt || 'idle'}`}
                  className={`panel conflict-panel ${hasConflicts ? 'has-conflicts' : ''}`}
                  aria-live="polite"
                >
                  <div className="panel-title">
                    <div>
                      <h2>Conflicts</h2>
                      <p>Live validation findings</p>
                    </div>
                    {hasConflicts ? <Badge tone="danger">{conflicts.data.length}</Badge> : <CheckCircle2 size={17} aria-hidden="true" />}
                  </div>
                  {conflicts.isPending ? (
                    <Loading labelText="Loading conflicts" />
                  ) : conflicts.isError ? (
                    <Failure error={conflicts.error} retry={() => conflicts.refetch()} />
                  ) : hasConflicts ? (
                    <ul className="conflict-list">
                      {conflicts.data.map((conflict, index) => (
                        <li key={`${conflict.issueCode}-${conflict.date}-${index}`}>
                          <AlertTriangle size={14} aria-hidden="true" />
                          <div>
                            <strong>{label(conflict.issueCode)}</strong>
                            <span>{conflict.date}</span>
                            <p>{conflict.message}</p>
                          </div>
                        </li>
                      ))}
                    </ul>
                  ) : (
                    <Empty title="No conflicts detected" description="Validate after any manual change to refresh this list." />
                  )}
                </section>

                {view === 'employee' && employeeId && (
                  <section className="panel">
                    <div className="panel-title">
                      <div>
                        <h2>Employee context</h2>
                        <p>Assignments, time off and availability</p>
                      </div>
                    </div>
                    {employeeDetail.isPending ? (
                      <Loading labelText="Loading employee details" />
                    ) : employeeDetail.isError ? (
                      <Failure error={employeeDetail.error} retry={() => employeeDetail.refetch()} />
                    ) : (
                      <Detail
                        pairs={[
                          ['Employee', `${employeeDetail.data.employee.firstName} ${employeeDetail.data.employee.lastName}`],
                          ['Code', employeeDetail.data.employee.employeeCode],
                          ['Assignments', (employeeDetail.data.assignments?.content || employeeDetail.data.assignments || []).length],
                          ['Weekly offs', (employeeDetail.data.offs?.content || employeeDetail.data.offs || []).length],
                          ['Approved leaves', (employeeDetail.data.leaves?.content || employeeDetail.data.leaves || []).filter((item) => item.status === 'APPROVED').length],
                          ['Availability overrides', (employeeDetail.data.availability?.content || employeeDetail.data.availability || []).length],
                        ]}
                      />
                    )}
                  </section>
                )}
              </aside>
            </div>
          </>
        ) : (
          <Empty title="No rosters for this period" description="Generate a roster to begin reviewing coverage." />
        )}
      </Result>

      {entryDialog && !removing && rosterId && (
        <RecordEditor
          title={entryDialog.mode === 'create' ? 'Add roster entry' : 'Edit roster entry'}
          fields={entryFields}
          record={entryDialog.entry || { scheduledDate: entryDialog.date || '', employeeId: entryDialog.employeeId || '' }}
          action={entryDialog.mode === 'create' ? 'Add entry' : 'Save changes'}
          save={(body) => (entryDialog.mode === 'create'
            ? rosterService.createEntry(rosterId, body)
            : rosterService.updateEntry(rosterId, entryDialog.entry.id, body))}
          onClose={() => setEntryDialog(null)}
          onSaved={() => {
            setEntryDialog(null)
            invalidateRoster()
          }}
          extraActions={entryDialog.mode === 'edit' && (
            <Button variant="danger" onClick={() => setRemoving(true)}>Remove entry</Button>
          )}
        />
      )}

      {removing && entryDialog?.entry && (
        <ConfirmDialog
          title="Remove roster entry?"
          description={`${entryDialog.entry.brandName} / ${entryDialog.entry.processName} on ${entryDialog.entry.scheduledDate}`}
          action="Remove entry"
          save={() => rosterService.deleteEntry(rosterId, entryDialog.entry.id)}
          onClose={() => setRemoving(false)}
          onSaved={() => {
            setRemoving(false)
            setEntryDialog(null)
            invalidateRoster()
          }}
        />
      )}
    </>
  )
}
