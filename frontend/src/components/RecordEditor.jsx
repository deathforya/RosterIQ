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
    const form = new FormData(event.currentTarget)
    const values = Object.fromEntries(fields.map(([key, , type]) => {
      if (type?.choices) return [key, form.getAll(key)]
      const value = form.get(key)?.trim() || null
      if (value !== null && type === 'number') return [key, Number(value)]
      if (value !== null && Array.isArray(type) && type.includes('true') && type.includes('false')) {
        return [key, value === 'true']
      }
      return [key, value]
    }))
    mutation.mutate(values)
  }

  return (
    <Dialog title={title} onClose={onClose} busy={mutation.isPending}>
      <form onSubmit={submit}>
        <div className="form-grid">
          {fields.map(([key, titleText, type = 'text', optional]) => {
            const lookup = lookups[references.indexOf(type)]
            const defaultValue = record[key] ?? (key === 'status' && Array.isArray(type) && type.includes('ACTIVE') ? 'ACTIVE' : '')
            const attributes = {
              name: key,
              required: !optional,
              defaultValue: typeof defaultValue === 'boolean' ? String(defaultValue) : defaultValue,
              disabled: mutation.isPending,
            }

            let control
            if (lookup) {
              control = lookup.isSuccess ? (
                <select key="ready" {...attributes}>
                  <option value="">
                    {optional ? 'None' : `Select ${titleText.toLowerCase()}`}
                  </option>
                  {lookup.data?.map((option) => (
                    <option key={option.id} value={option.id}>{nameOf(option)}</option>
                  ))}
                </select>
              ) : (
                <select key="loading" disabled>
                  <option>{lookup.isPending ? 'Loading…' : 'Options unavailable'}</option>
                </select>
              )
            } else if (Array.isArray(type)) {
              control = (
                <select {...attributes}>
                  <option value="" disabled>Select {titleText.toLowerCase()}</option>
                  {type.map((option) => <option key={option} value={option}>{label(option)}</option>)}
                </select>
              )
            } else if (type?.choices) {
              control = (
                <select {...attributes} multiple size={type.choices.length} defaultValue={record[key] ?? []}>
                  {type.choices.map((option) => <option key={option} value={option}>{label(option)}</option>)}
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
