import { useMutation, useQueries } from '@tanstack/react-query'
import { allPages, nameOf, services } from '../services/catalogs.js'
import { label } from '../utils/format.js'
import { Button, Dialog, Failure, Field } from './Workspace.jsx'

export function RecordEditor({ title, fields, record = {}, save, onClose, onSaved, params = {}, action = 'Save changes', extraActions = null }) {
  const references = [...new Set(fields.map((field) => field[2]).filter((type) => typeof type === 'string' && services[type]))]
  const lookups = useQueries({
    queries: references.map((key) => ({
      queryKey: [key, 'options', params[key] || {}],
      queryFn: () => allPages(services[key].list, params[key]),
      retry: false,
    })),
  })
  const mutation = useMutation({ mutationFn: save, onSuccess: onSaved })

  function submit(event) {
    event.preventDefault()
    const values = Object.fromEntries(new FormData(event.currentTarget))
    for (const key of Object.keys(values)) {
      values[key] = String(values[key]).trim() || null
    }
    mutation.mutate(values)
  }

  return (
    <Dialog title={title} onClose={onClose} busy={mutation.isPending}>
      <form onSubmit={submit}>
        <div className="form-grid">
          {fields.map(([key, titleText, type = 'text', optional]) => {
            const lookup = lookups[references.indexOf(type)]
            const attributes = {
              key,
              name: key,
              required: !optional,
              defaultValue: record[key] ?? (key === 'status' ? 'ACTIVE' : ''),
              disabled: mutation.isPending,
            }

            let control
            if (lookup) {
              control = (
                <select {...attributes}>
                  <option value="">
                    {lookup.isPending ? 'Loading…' : optional ? 'None' : `Select ${titleText.toLowerCase()}`}
                  </option>
                  {lookup.data?.map((option) => (
                    <option key={option.id} value={option.id}>{nameOf(option)}</option>
                  ))}
                </select>
              )
            } else if (Array.isArray(type)) {
              control = (
                <select {...attributes}>
                  <option value="" disabled>Select {titleText.toLowerCase()}</option>
                  {type.map((option) => <option key={option} value={option}>{label(option)}</option>)}
                </select>
              )
            } else if (type === 'textarea') {
              control = <textarea {...attributes} rows={3} maxLength={500} />
            } else {
              control = <input {...attributes} type={type} />
            }

            return <Field key={key} title={titleText + (optional ? ' (optional)' : '')}>{control}</Field>
          })}
        </div>

        {lookups.filter((query) => query.isError).map((query, index) => (
          <Failure key={`lookup-${index}`} error={query.error} retry={() => query.refetch()} />
        ))}
        {mutation.isError && <Failure error={mutation.error} />}

        <footer className="dialog-actions">
          {extraActions}
          <Button type="button" onClick={onClose} disabled={mutation.isPending}>Cancel</Button>
          <Button type="submit" variant="primary" busy={mutation.isPending} disabled={mutation.isPending || lookups.some((query) => !query.isSuccess)}>
            {mutation.isPending ? 'Saving…' : action}
          </Button>
        </footer>
      </form>
    </Dialog>
  )
}

export function Confirm({ title, description, action, save, onClose, onSaved }) {
  const mutation = useMutation({ mutationFn: save, onSuccess: onSaved })

  return (
    <Dialog title={title} description={description} onClose={onClose} busy={mutation.isPending}>
      {mutation.isError && <Failure error={mutation.error} />}
      <footer className="dialog-actions">
        <Button type="button" onClick={onClose} disabled={mutation.isPending}>Back</Button>
        <Button type="button" variant="danger" busy={mutation.isPending} onClick={() => mutation.mutate()}>
          {mutation.isPending ? 'Saving…' : action}
        </Button>
      </footer>
    </Dialog>
  )
}
