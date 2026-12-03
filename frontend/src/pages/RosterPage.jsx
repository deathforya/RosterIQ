import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, CheckCircle2, Plus } from 'lucide-react'
import { useAuth } from '../hooks/useAuth.js'
import {
  assignmentService,
  availabilityService,
  brandService,
  employeeService,
  holidayService,
  leaveService,
  podService,
  processService,
  rosterService,
  weeklyOffService,
} from '../services/domainServices.js'
import { allPages } from '../services/catalogs.js'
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
import { CoverageByDay, ReplaceStaff } from '../components/RosterCoverage.jsx'

const monthNames = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
const weekdays = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY']
const views = ['company', 'pod', 'brand', 'process', 'employee']
const entryFields = [
  ['employeeId', 'Employee', 'employees'],
  ['brandId', 'Brand', 'brands'],
  ['processId', 'Process', 'processes'],
  ['scheduledDate', 'Scheduled date', 'date'],
]

const assignmentKey = (employee, brand, process, date) => [employee, brand, process, date].join(':')

function absenceLabels(employee, day, holidays) {
  const labels = holidays.filter((holiday) => holiday.date === day.key).map((holiday) => holiday.name)
  const isEffective = (record) => record.effectiveFrom <= day.key && (!record.effectiveTo || record.effectiveTo >= day.key)
  for (const off of employee?.offs || []) {
    if (off.active && off.dayOfWeek === day.weekday && isEffective(off)) {
      labels.push(off.preferred ? 'Preferred off' : 'Weekly off')
    }
  }
  for (const leave of employee?.leaves || []) {
    if (leave.status === 'APPROVED' && leave.startDate <= day.key && leave.endDate >= day.key) {
      labels.push(label(leave.leaveType))
    }
  }
  if (employee?.availability.some((item) => item.date === day.key && item.status === 'UNAVAILABLE')) {
    labels.push('Unavailable')
  }
  return labels
}

export default function RosterPage() {
  const [params, setParams] = useSearchParams()
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const canManage = user?.role === 'ADMIN' || user?.role === 'OPERATIONS_MANAGER'

  const [view, setView] = useState(() => user?.role === 'POD_LEAD' ? 'pod' : 'company')
  const [year, setYear] = useState(() => Number(params.get('year')) || CURRENT_YEAR)
  const [month, setMonth] = useState(() => Number(params.get('month')) || CURRENT_MONTH)
  const [brandId, setBrandId] = useState('')
  const [podId, setPodId] = useState('')
  const [processId, setProcessId] = useState('')
  const [employeeId, setEmployeeId] = useState('')
  const [region, setRegion] = useState('IN')
  const [selectedRosterId, setSelectedRosterId] = useState(params.get('id') || null)
  const [entryDialog, setEntryDialog] = useState(null)
  const [removing, setRemoving] = useState(false)
  const [publishing, setPublishing] = useState(false)
  const [replacement, setReplacement] = useState(null)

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

  const brands = useQuery({ queryKey: ['brands', 'roster-options'], queryFn: () => allPages(brandService.list) })
  const pods = useQuery({ queryKey: ['pods', 'roster-options'], queryFn: () => allPages(podService.list), enabled: canManage })
  const processes = useQuery({ queryKey: ['processes', 'roster-options'], queryFn: () => allPages(processService.list) })
  const listParams = { month, year }
  const rosters = useQuery({ queryKey: ['rosters', listParams], queryFn: () => allPages(rosterService.list, listParams) })
  const company = (rosters.data || []).find((roster) => !roster.brandId && !roster.podId)
  const scopedBrand = view === 'brand' ? brandId : ''
  const scopedPod = view === 'pod' ? podId : ''
  const availableRosters = (rosters.data || []).filter((roster) => {
    if (view === 'company' && canManage) return roster.id === company?.id
    if (scopedBrand) return roster.id === company?.id || roster.brandId === scopedBrand
    if (scopedPod) return roster.id === company?.id || roster.podId === scopedPod
    return true
  })
  const activeRoster = availableRosters.find((roster) => roster.id === selectedRosterId)
    || availableRosters.find((roster) => (scopedBrand && roster.brandId === scopedBrand) || (scopedPod && roster.podId === scopedPod))
    || availableRosters.find((roster) => roster.id === company?.id) || availableRosters[0]
  const rosterId = activeRoster?.id
  const canEdit = canManage && rosterId && activeRoster.status !== 'PUBLISHED'
  const staff = useQuery({
    queryKey: ['rosterStaff', rosterId],
    queryFn: () => rosterService.staff(rosterId),
    enabled: Boolean(rosterId),
  })

  const entries = useQuery({
    queryKey: ['rosterEntries', rosterId],
    queryFn: () => allPages((params) => rosterService.entries(rosterId, params)),
    enabled: Boolean(rosterId),
  })
  const review = useQuery({
    queryKey: ['rosterReview', rosterId],
    queryFn: () => rosterService.review(rosterId),
    enabled: Boolean(rosterId),
  })

  const invalidateRoster = (id = rosterId) => {
    queryClient.invalidateQueries({ queryKey: ['rosters'] })
    queryClient.invalidateQueries({ queryKey: ['rosterEntries', id] })
    queryClient.invalidateQueries({ queryKey: ['rosterReview', id] })
    queryClient.invalidateQueries({ queryKey: ['rosterStaff', id] })
  }

  const generate = useMutation({
    mutationFn: () => rosterService.generate({
      month,
      year,
      brandId: scopedBrand || null,
      podId: scopedPod || null,
      region: region.trim() || null,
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
        weekday: weekdays[date.getDay()],
        weekend: date.getDay() === 0 || date.getDay() === 6,
      }
    })
  }, [year, month])

  const filteredEntries = useMemo(() => {
    let list = (entries.data || []).filter((entry) => entry.status === 'SCHEDULED')
    if (view === 'process' && processId) list = list.filter((entry) => entry.processId === processId)
    if (view === 'employee' && employeeId) list = list.filter((entry) => entry.employeeId === employeeId)
    if (view === 'brand' && brandId) list = list.filter((entry) => entry.brandId === brandId)
    if (view === 'pod' && podId) {
      const podOf = new Map((staff.data || []).map((employee) => [employee.id, employee.podId]))
      list = list.filter((entry) => podOf.get(entry.employeeId) === podId)
    }
    return list
  }, [entries.data, view, processId, employeeId, brandId, podId, staff.data])

  const employeeRows = useMemo(() => {
    const rows = new Map()
    for (const employee of staff.data || []) {
      if (view === 'company' || (view === 'pod' && (!podId || employee.podId === podId))
        || (view === 'employee' && employee.id === employeeId)) {
        rows.set(employee.id, { id: employee.id, name: employee.name, cells: {} })
      }
    }
    for (const entry of filteredEntries) {
      if (!rows.has(entry.employeeId)) {
        rows.set(entry.employeeId, { id: entry.employeeId, name: entry.employeeName, cells: {} })
      }
      const cells = rows.get(entry.employeeId).cells
      cells[entry.scheduledDate] = [...(cells[entry.scheduledDate] || []), entry]
    }
    return [...rows.values()]
  }, [filteredEntries, staff.data, view, podId, employeeId])

  const employeeDetail = useQuery({
    queryKey: ['employeeDetail', employeeId],
    enabled: view === 'employee' && Boolean(employeeId),
    queryFn: async () => {
      const [employee, assignments, offs, leaves, availability] = await Promise.all([
        employeeService.get(employeeId),
        allPages((params) => assignmentService.byEmployee(employeeId, params)),
        allPages(weeklyOffService.list, { employeeId }),
        allPages((params) => leaveService.byEmployee(employeeId, params)),
        allPages(availabilityService.list, { employeeId }),
      ])
      return { employee, assignments, offs, leaves, availability }
    },
  })

  const holidays = useQuery({
    queryKey: ['holidays', 'roster-period', year, month],
    queryFn: () => allPages(holidayService.list, { fromDate: calendarDays[0].key, toDate: calendarDays.at(-1).key }),
    enabled: Boolean(rosterId) && view === 'employee',
  })
  const monthHolidays = (holidays.data || []).filter((holiday) => !holiday.region
    || holiday.region.trim().toUpperCase() === activeRoster?.region?.trim().toUpperCase())
  const conflicts = review.data?.conflicts || []
  const coverage = review.data?.coverage || []
  const otherBlockers = conflicts.filter((conflict) => conflict.blocking && conflict.issueCode !== 'INSUFFICIENT_COVERAGE').length
  const preferences = conflicts.filter((conflict) => !conflict.blocking).length
  const staffNames = new Map((staff.data || []).map((employee) => [employee.id, employee.name]))
  const flaggedAssignments = new Set(conflicts.filter((conflict) => conflict.blocking && conflict.employeeId)
    .map((conflict) => assignmentKey(conflict.employeeId, conflict.brandId, conflict.processId, conflict.date)))
  const displayedConflicts = conflicts.filter((conflict) => (!scopedBrand || conflict.brandId === scopedBrand)
    && (view !== 'process' || !processId || conflict.processId === processId)
    && (view !== 'employee' || !employeeId || conflict.employeeId === employeeId))
    .sort((first, second) => Number(second.blocking) - Number(first.blocking))
  const hasConflicts = displayedConflicts.length > 0
  const filteredCoverage = coverage.filter((slot) => (!scopedBrand || slot.brandId === scopedBrand)
    && (view !== 'process' || !processId || slot.processId === processId))

  function findCover(slot) {
    const invalid = conflicts.filter((conflict) => conflict.blocking && conflict.date === slot.date
      && conflict.brandId === slot.brandId && conflict.processId === slot.processId)
    const entry = entries.data?.find((item) => item.status === 'SCHEDULED'
      && item.scheduledDate === slot.date && item.brandId === slot.brandId && item.processId === slot.processId
      && invalid.some((conflict) => conflict.employeeId === item.employeeId))
    setReplacement({ slot, entry })
  }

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
            <Select value={view} onChange={(event) => { setView(event.target.value); setSelectedRosterId(null) }} aria-label="Roster view">
              {views.filter((name) => canManage || name !== 'company')
                .map((name) => <option key={name} value={name}>{label(name)}</option>)}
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

          {canManage && (
            <Field title="Holiday region">
              <input value={region} onChange={(event) => setRegion(event.target.value)} maxLength={80} aria-label="Holiday region" />
            </Field>
          )}

          {view === 'brand' && (
            <Field title="Brand">
              <Select value={brandId} onChange={(event) => { setBrandId(event.target.value); setSelectedRosterId(null) }} aria-label="Brand">
                <option value="">All brands</option>
                {(brands.data || []).map((brand) => <option key={brand.id} value={brand.id}>{brand.name}</option>)}
              </Select>
            </Field>
          )}
          {view === 'pod' && canManage && (
            <Field title="Pod">
              <Select value={podId} onChange={(event) => { setPodId(event.target.value); setSelectedRosterId(null) }} aria-label="Pod">
                <option value="">All pods</option>
                {(pods.data || []).map((pod) => <option key={pod.id} value={pod.id}>{pod.name}</option>)}
              </Select>
            </Field>
          )}
          {view === 'process' && (
            <Field title="Process">
              <Select value={processId} onChange={(event) => setProcessId(event.target.value)} aria-label="Process">
                <option value="">All processes</option>
                {(processes.data || []).map((process) => <option key={process.id} value={process.id}>{process.name}</option>)}
              </Select>
            </Field>
          )}
          {view === 'employee' && (
            <Field title="Employee">
              <Select value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} aria-label="Employee">
                <option value="">All employees</option>
                {(staff.data || []).map((employee) => (
                  <option key={employee.id} value={employee.id}>{employee.name}</option>
                ))}
              </Select>
            </Field>
          )}

          {canManage && activeRoster && (
            <div className="control-action">
              <Button busy={validate.isPending} onClick={() => validate.mutate()}>
                {validate.isPending ? 'Validating…' : 'Validate roster'}
              </Button>
              {canEdit && review.isSuccess && !conflicts.some((conflict) => conflict.blocking) && (
                <Button onClick={() => setPublishing(true)}>Publish roster</Button>
              )}
            </div>
          )}
        </div>

        {(brands.isError || pods.isError || processes.isError || staff.isError || holidays.isError) && (
          <Failure error={brands.error || pods.error || processes.error || staff.error || holidays.error} />
        )}
      </section>

      <Result query={rosters}>
        {activeRoster ? (
          <>
            {availableRosters.length > 1 && (
              <div className="roster-list" aria-label="Generated rosters">
                {availableRosters.map((roster) => (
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
                  <span>Assignments</span>
                  <strong>{entries.data?.length ?? activeRoster.totalEntries}</strong>
                </Card>
                <Card className="summary-tile">
                  <span>Coverage gaps</span>
                  <strong>{review.isSuccess ? coverage.filter((slot) => slot.covered < slot.required).length : activeRoster.uncoveredCount}</strong>
                </Card>
                <Card className="summary-tile">
                  <span>Other blockers</span>
                  <strong>{review.isSuccess ? otherBlockers : '—'}</strong>
                </Card>
                <Card className="summary-tile">
                  <span>Preferences</span>
                  <strong>{review.isSuccess ? preferences : '—'}</strong>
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
                    {canEdit && (
                      <Button onClick={() => setEntryDialog({ mode: 'create' })}>
                        <Plus size={15} aria-hidden="true" /> Add entry
                      </Button>
                    )}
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
                              const dailyEntries = row.cells[day.key] || []
                              const notes = view === 'employee'
                                ? absenceLabels(row.id === employeeId ? employeeDetail.data : undefined, day, monthHolidays)
                                : []
                              return (
                                <td key={day.key} className={day.weekend ? 'weekend' : ''}>
                                  {[...new Set(notes)].map((note) => <span className="roster-day-note" key={note}>{note}</span>)}
                                  {dailyEntries.map((entry) => {
                                    const blocked = flaggedAssignments.has(assignmentKey(
                                      entry.employeeId, entry.brandId, entry.processId, entry.scheduledDate,
                                    ))
                                    return (
                                      <button key={entry.id} type="button"
                                        className={`roster-cell ${canEdit ? 'editable' : ''} ${blocked ? 'blocked' : ''}`}
                                        title={`${entry.brandName} / ${entry.processName} on ${entry.scheduledDate}${blocked ? ' · Blocking conflict' : ''}`}
                                        disabled={!canEdit} onClick={() => setEntryDialog({ mode: 'edit', entry })}>
                                        {blocked && <AlertTriangle size={12} aria-label="Blocking conflict" />}
                                        {entry.brandName} / {entry.processName}
                                      </button>
                                    )
                                  })}
                                  {!dailyEntries.length && !notes.length && (canEdit ? (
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
                                  ))}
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
                  className={`panel conflict-panel ${hasConflicts ? 'has-conflicts' : ''}`}
                  aria-live="polite"
                >
                  <div className="panel-title">
                    <div>
                      <h2>Conflicts</h2>
                      <p>Live validation findings</p>
                    </div>
                    {hasConflicts ? <Badge tone={displayedConflicts.some((item) => item.blocking) ? 'danger' : 'neutral'}>
                      {displayedConflicts.length}
                    </Badge> : <CheckCircle2 size={17} aria-hidden="true" />}
                  </div>
                  {review.isPending ? (
                    <Loading labelText="Loading conflicts" />
                  ) : review.isError ? (
                    <Failure error={review.error} retry={() => review.refetch()} />
                  ) : hasConflicts ? (
                    <ul className="conflict-list">
                      {displayedConflicts.map((conflict, index) => (
                        <li key={`${conflict.issueCode}-${conflict.date}-${index}`}>
                          <AlertTriangle size={14} aria-hidden="true" />
                          <div>
                            <strong>{label(conflict.issueCode)}</strong>
                            <span>{[conflict.date, staffNames.get(conflict.employeeId),
                              conflict.blocking ? 'Blocking' : 'Preference'].filter(Boolean).join(' · ')}</span>
                            <p>{conflict.message}</p>
                          </div>
                        </li>
                      ))}
                    </ul>
                  ) : (
                    <Empty title="No conflicts for this selection" />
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
                          ['Assignments', employeeDetail.data.assignments.length],
                          ['Weekly offs', employeeDetail.data.offs.length],
                          ['Approved leaves', employeeDetail.data.leaves.filter((item) => item.status === 'APPROVED').length],
                          ['Availability overrides', employeeDetail.data.availability.length],
                        ]}
                      />
                    )}
                  </section>
                )}
              </aside>
            </div>
            {view !== 'employee' && review.isSuccess && (
              <CoverageByDay key={rosterId} slots={filteredCoverage} days={calendarDays}
                onFindCover={canEdit && entries.isSuccess ? findCover : undefined} />
            )}
          </>
        ) : (
          <Empty title="No rosters for this period" description="Generate a roster to begin reviewing coverage." />
        )}
      </Result>

      {entryDialog && !removing && canEdit && (
        <RecordEditor
          title={entryDialog.mode === 'create' ? 'Add roster entry' : 'Edit roster entry'}
          fields={entryFields}
          record={entryDialog.entry || {
            scheduledDate: entryDialog.date || '', employeeId: entryDialog.employeeId || employeeId,
            brandId: activeRoster.brandId || scopedBrand, processId: view === 'process' ? processId : '',
          }}
          params={{ employees: activeRoster.podId ? { podId: activeRoster.podId } : {} }}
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

      {publishing && canEdit && (
        <ConfirmDialog title="Publish this roster?" description="Publishing locks the roster for editing."
          action="Publish roster" save={() => rosterService.publish(rosterId)} onClose={() => setPublishing(false)}
          onSaved={() => { setPublishing(false); invalidateRoster() }} />
      )}

      {replacement && canEdit && (
        <ReplaceStaff rosterId={rosterId} slot={replacement.slot} entry={replacement.entry}
          onClose={() => setReplacement(null)} onSaved={() => { setReplacement(null); invalidateRoster() }} />
      )}
    </>
  )
}
