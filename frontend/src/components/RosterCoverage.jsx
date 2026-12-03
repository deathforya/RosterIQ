import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { rosterService } from '../services/domainServices.js'
import { Badge, Button, Dialog, Empty, Failure, Field, Result, Select, Table } from './Workspace.jsx'

export function CoverageByDay({ slots, days, onFindCover }) {
  const [selectedDate, setSelectedDate] = useState('')
  const date = selectedDate || slots.find((slot) => slot.covered < slot.required)?.date || days[0]?.key
  const rows = slots.filter((slot) => slot.date === date)
    .sort((a, b) => a.brandName.localeCompare(b.brandName) || a.processName.localeCompare(b.processName))
  const columns = ['Brand', 'Process', 'Shift', 'Eligible staff', 'Required', 'Coverage']
  if (onFindCover) columns.push('Action')

  return (
    <section className="panel">
      <div className="panel-title">
        <h2>Daily coverage</h2>
        <Field title="Coverage date">
          <Select value={date} onChange={(event) => setSelectedDate(event.target.value)}>
            {days.map((day) => <option key={day.key} value={day.key}>{day.key}</option>)}
          </Select>
        </Field>
      </div>
      <Table ariaLabel="Daily brand and process coverage" rows={rows} columns={columns}
        empty="No coverage required on this date"
        render={(slot) => {
          const gap = slot.covered < slot.required
          return [
            slot.brandName, slot.processName,
            slot.shiftStart && slot.shiftEnd ? `${slot.shiftStart.slice(0, 5)}–${slot.shiftEnd.slice(0, 5)}` : 'Flexible',
            slot.covered, slot.required,
            <Badge key="coverage" tone={gap ? 'danger' : 'neutral'}>{gap ? `Short by ${slot.required - slot.covered}` : 'Covered'}</Badge>,
            ...(onFindCover ? [gap ? <Button key="find-cover" onClick={() => onFindCover(slot)}>Find cover</Button> : null] : []),
          ]
        }}
      />
    </section>
  )
}

export function ReplaceStaff({ rosterId, slot, entry, onClose, onSaved }) {
  const [selected, setSelected] = useState('')
  const { brandId, processId, date } = slot
  const candidates = useQuery({
    queryKey: ['rosterReplacements', rosterId, brandId, processId, date],
    queryFn: () => rosterService.replacements(rosterId, { brandId, processId, date }),
    staleTime: 0,
  })
  const save = useMutation({
    mutationFn: () => {
      const body = { brandId, processId, scheduledDate: date, employeeId: selected }
      return entry ? rosterService.updateEntry(rosterId, entry.id, body) : rosterService.createEntry(rosterId, body)
    },
    onSuccess: onSaved,
  })

  return (
    <Dialog title={entry ? 'Replace rostered employee' : 'Add eligible cover'}
      description={`${slot.brandName} / ${slot.processName} · ${date}`} onClose={onClose} busy={save.isPending}>
      <div className="dialog-copy">
        <Result query={candidates}>
          {candidates.data?.length ? (
            <Field title="Eligible replacement">
              <Select value={selected} onChange={(event) => setSelected(event.target.value)}>
                <option value="">Choose an employee</option>
                {candidates.data.map((candidate) => (
                  <option value={candidate.id} key={candidate.id}>
                    {candidate.name}{candidate.preferredOff ? ' (preferred off)' : ''}
                  </option>
                ))}
              </Select>
            </Field>
          ) : (
            <Empty title="No eligible replacement">
              Review <Link to="/assignments">assignments</Link> or <Link to="/scheduling-rules">availability</Link> for this date.
            </Empty>
          )}
        </Result>
      </div>
      {save.isError && <Failure error={save.error} />}
      <footer className="dialog-actions">
        <Button type="button" onClick={onClose}>Close</Button>
        <Button variant="primary" busy={save.isPending} disabled={!selected || candidates.isFetching}
          onClick={() => save.mutate()}>{entry ? 'Replace employee' : 'Add to roster'}</Button>
      </footer>
    </Dialog>
  )
}
