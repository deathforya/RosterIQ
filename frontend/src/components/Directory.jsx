import { useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus, Search } from 'lucide-react'
import { nameOf, schemas, services } from '../services/catalogs.js'
import { useAuth } from '../hooks/useAuth.js'
import { label } from '../utils/format.js'
import {
  Button,
  Detail,
  Dialog,
  Header,
  Pager,
  Result,
  Status,
  Table,
} from './Workspace.jsx'
import { Confirm, RecordEditor } from './RecordEditor.jsx'

export default function Directory({ kind }) {
  const schema = schemas[kind]
  const service = services[kind]
  const queryClient = useQueryClient()
  const { user } = useAuth()

  const manage = user?.role !== 'POD_LEAD'
  const restricted = !manage && ['employees', 'pods'].includes(kind)

  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [mode, setMode] = useState('')
  const [item, setItem] = useState({})

  const params = {
    page,
    size: 15,
    sort: schema.sort || (kind === 'employees' ? 'firstName,asc' : kind === 'holidays' ? 'date,asc' : 'name,asc'),
    ...(schema.noSearch ? {} : { [kind === 'holidays' ? 'region' : 'search']: search || undefined }),
    status: status || undefined,
  }

  const query = useQuery({
    queryKey: [kind, 'directory', params, user?.employeeId],
    queryFn: async () => {
      if (!restricted) return service.list(params)
      if (!user?.employeeId) return { content: [], totalPages: 0, totalElements: 0 }
      const employee = await services.employees.get(user.employeeId)
      if (kind === 'pods') {
        if (!employee.podId) return { content: [], totalPages: 0, totalElements: 0 }
        const pod = await service.get(employee.podId)
        return { content: [pod], totalPages: 1, totalElements: 1 }
      }
      return { content: [employee], totalPages: 1, totalElements: 1 }
    },
  })

  const close = () => setMode('')
  const done = () => {
    queryClient.invalidateQueries({ queryKey: [kind] })
    close()
  }
  const open = (nextMode, row = {}) => {
    setItem(row)
    setMode(nextMode)
  }

  const title = label(kind)
  const hasStatus = schema.fields.some((field) => field[0] === 'status')
  const fields = schema.fields.filter((field) => !(kind === 'pods' && mode === 'new' && field[0] === 'leadEmployeeId'))
  const detailPairs = schema.fields.map(([key, titleText]) => {
    if (key === 'status') return [titleText, label(item.status)]
    if (key === 'leadEmployeeId') return [titleText, item.leadName]
    const nameKey = `${key.slice(0, -2)}Name`
    if (key.endsWith('Id') && item[nameKey] != null) return [titleText, item[nameKey]]
    return [titleText, item[key]]
  })

  return (
    <>
      <Header title={title} description={schema.description}>
        {manage && (
          <Button variant="primary" onClick={() => open('new')}>
            <Plus size={16} aria-hidden="true" /> Add {schema.singular}
          </Button>
        )}
      </Header>

      <section className="panel">
        <div className="panel-title">
          <div>
            <h2>{restricted ? `Your ${schema.singular}` : `${title} directory`}</h2>
            <p>{restricted ? 'Scoped to your account and pod.' : 'Search, review and maintain records.'}</p>
          </div>
        </div>

        {!restricted && (!schema.noSearch || hasStatus) && (
          <div className="toolbar">
            {!schema.noSearch && (
              <label className="search">
                <Search size={16} aria-hidden="true" />
                <input
                  aria-label={`Search ${kind}`}
                  placeholder={kind === 'holidays' ? 'Filter by region' : `Search ${kind}…`}
                  value={search}
                  onChange={(event) => {
                    setPage(0)
                    setSearch(event.target.value)
                  }}
                />
              </label>
            )}
            {hasStatus && (
              <select aria-label="Filter status" value={status} onChange={(event) => { setPage(0); setStatus(event.target.value) }}>
                <option value="">All statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            )}
          </div>
        )}

        <Result query={query}>
          <Table
            ariaLabel={`${title} directory`}
            columns={['Name', ...schema.columns.map((column) => column[1])]}
            rows={query.data?.content || []}
            empty="No matching records"
            render={(row) => [
              <button key="name" type="button" className="link name-link" onClick={() => open('detail', row)}>{nameOf(row)}</button>,
              ...schema.columns.map(([key]) => (
                key === 'status'
                  ? <Status key={key} value={row[key]} />
                  : <span key={key}>{row[key] || (key === 'region' ? 'All regions' : '—')}</span>
              )),
            ]}
          />
          <Pager data={query.data} page={page} onChange={setPage} />
        </Result>
      </section>

      {mode === 'detail' && (
        <Dialog title={nameOf(item)} onClose={close}>
          <Detail pairs={detailPairs} />
          {manage && (
            <footer className="dialog-actions">
              {kind === 'holidays' && (
                <Button variant="danger" onClick={() => setMode('delete')}>Delete holiday</Button>
              )}
              {kind === 'assignments' && item.status === 'ACTIVE' && item.effectiveTo == null && (
                <Button onClick={() => setMode('end')}>End assignment</Button>
              )}
              <Button variant="primary" onClick={() => setMode('edit')}>
                <Pencil size={15} aria-hidden="true" /> Edit {schema.singular}
              </Button>
            </footer>
          )}
        </Dialog>
      )}

      {['new', 'edit'].includes(mode) && (
        <RecordEditor
          title={`${mode === 'new' ? 'Add' : 'Edit'} ${schema.singular}`}
          fields={fields}
          record={item}
          params={kind === 'pods' ? { employees: { podId: item.id } } : {}}
          save={(body) => (mode === 'new' ? service.create(body) : service.update(item.id, body))}
          onClose={close}
          onSaved={done}
        />
      )}

      {mode === 'end' && (
        <RecordEditor
          title="End assignment"
          fields={[['effectiveTo', 'End date', 'date']]}
          record={item}
          action="End assignment"
          save={(body) => service.end(item.id, body)}
          onClose={close}
          onSaved={done}
        />
      )}

      {mode === 'delete' && (
        <Confirm
          title="Delete holiday?"
          description={`${item.name} · ${item.date}`}
          action="Delete holiday"
          save={() => service.remove(item.id)}
          onClose={close}
          onSaved={done}
        />
      )}
    </>
  )
}
