import { useEffect, useId, useRef, useState } from 'react'
import {
  AlertCircle,
  CalendarRange,
  ChevronLeft,
  ChevronRight,
  Inbox,
  Loader2,
  RefreshCw,
  X,
} from 'lucide-react'
import { label } from '../utils/format.js'

export function Brand() {
  return (
    <span className="wordmark">
      <span className="brand-icon"><CalendarRange size={20} /></span>
      <span>Roster<span className="brand-iq">IQ</span></span>
    </span>
  )
}

export function Badge({ children, tone = 'neutral' }) {
  return <span className={`badge badge-${tone}`}>{children}</span>
}

export function Status({ value }) {
  const slug = String(value ?? 'unknown').toLowerCase()
  return <span className={`status s-${slug}`}>{label(value)}</span>
}

export function Button({ children, variant = 'secondary', busy = false, className = '', ...props }) {
  return (
    <button {...props} className={`btn btn-${variant} ${className}`.trim()} disabled={busy || props.disabled}>
      {busy && <Loader2 className="spin" size={15} aria-hidden="true" />}
      {children}
    </button>
  )
}

export function Field({ title, hint, children }) {
  return (
    <label className="field">
      <span className="field-label">{title}</span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  )
}

export function Input(props) {
  return <input className="input" {...props} />
}

export function Select({ children, ...props }) {
  return <select className="select" {...props}>{children}</select>
}

export function Textarea(props) {
  return <textarea className="textarea" {...props} />
}

export function Card({ children, className = '' }) {
  return <section className={`panel ${className}`.trim()}>{children}</section>
}

export function Header({ title, description, children }) {
  return (
    <div className="page-head">
      <div>
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {children && <div className="page-actions">{children}</div>}
    </div>
  )
}

export function Detail({ pairs }) {
  return (
    <dl className="details">
      {pairs.map(([key, value]) => (
        <div key={key}>
          <dt>{key}</dt>
          <dd>{value ?? '—'}</dd>
        </div>
      ))}
    </dl>
  )
}

export function Empty({ title, children }) {
  return (
    <div className="empty">
      <Inbox size={26} aria-hidden="true" />
      <strong>{title}</strong>
      {children && <p>{children}</p>}
    </div>
  )
}

export function Loading({ labelText = 'Loading' }) {
  return (
    <div className="skeleton" role="status" aria-label={labelText}>
      <i /><i /><i />
    </div>
  )
}

export function Failure({ error, retry }) {
  const payload = error?.response?.data
  const rawFields = payload?.validationErrors
  const fields = Array.isArray(rawFields)
    ? rawFields.map((item) => (typeof item === 'string' ? item : item?.message)).filter(Boolean)
    : Object.entries(rawFields || {}).map(([key, value]) => `${key}: ${Array.isArray(value) ? value.join(', ') : value}`)
  const message = fields.join(' · ') || payload?.message || error?.message || 'Unable to reach the service. Please try again.'

  return (
    <div className="failure" role="alert">
      <AlertCircle size={17} aria-hidden="true" />
      <span>{message}</span>
      {retry && (
        <button type="button" className="link" onClick={retry}>
          <RefreshCw size={13} aria-hidden="true" /> Retry
        </button>
      )}
    </div>
  )
}

export function ErrorState({ error, retry }) {
  return <Failure error={error} retry={retry} />
}

export function Result({ query, children }) {
  if (query.isPending) return <Loading />
  if (query.isError) return <Failure error={query.error} retry={() => query.refetch()} />
  return children
}

export function Table({ columns, rows, render, empty = 'No records found', ariaLabel }) {
  if (!rows.length) return <Empty title={empty} />
  return (
    <div className="table-scroll" role="region" aria-label={ariaLabel || 'Data table'} tabIndex={0}>
      <table>
        <thead>
          <tr>
            {columns.map((column) => <th scope="col" key={column}>{column}</th>)}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, rowIndex) => (
            <tr key={row.id ?? rowIndex}>
              {render(row).map((cell, cellIndex) => (
                <td key={columns[cellIndex] ?? cellIndex}>{cell ?? '—'}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

export function Pager({ data, page, onChange }) {
  if (!data) return null
  const totalPages = Math.max(1, data.totalPages || 1)
  return (
    <div className="pager">
      <span>{data.totalElements ?? 0} records</span>
      <div>
        <button className="icon-btn" aria-label="Previous page" title="Previous page" disabled={!page} onClick={() => onChange(page - 1)}>
          <ChevronLeft size={16} />
        </button>
        <span>Page {page + 1} of {totalPages}</span>
        <button className="icon-btn" aria-label="Next page" title="Next page" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>
          <ChevronRight size={16} />
        </button>
      </div>
    </div>
  )
}

export function Dialog({ title, description, onClose, children, busy = false }) {
  const ref = useRef(null)
  const timer = useRef(null)
  const [closing, setClosing] = useState(false)
  const headingId = useId()
  const descriptionId = useId()

  useEffect(() => {
    const element = ref.current
    const previousOverflow = document.body.style.overflow
    if (element && !element.open) element.showModal()
    document.body.style.overflow = 'hidden'
    return () => {
      window.clearTimeout(timer.current)
      document.body.style.overflow = previousOverflow
      if (element?.open) element.close()
    }
  }, [])

  function requestClose() {
    if (busy || closing) return
    setClosing(true)
    const reduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    timer.current = window.setTimeout(onClose, reduced ? 0 : 160)
  }

  return (
    <dialog
      ref={ref}
      className={`dialog ${closing ? 'closing' : ''}`.trim()}
      aria-labelledby={headingId}
      aria-describedby={description ? descriptionId : undefined}
      aria-modal="true"
      onClick={(event) => {
        if (event.target === event.currentTarget) requestClose()
      }}
      onCancel={(event) => {
        event.preventDefault()
        requestClose()
      }}
    >
      <header className="dialog-head">
        <div>
          <h2 id={headingId}>{title}</h2>
          {description && <p id={descriptionId}>{description}</p>}
        </div>
        <button
          type="button"
          className="icon-btn"
          disabled={busy}
          aria-label="Close dialog"
          title="Close"
          onClick={requestClose}
        >
          <X size={18} />
        </button>
      </header>
      {children}
    </dialog>
  )
}

export function ConfirmDialog({ title, description, action = 'Confirm', save, onClose, onSaved }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  async function confirm() {
    setBusy(true)
    setError(null)
    try {
      await save()
      onSaved?.()
    } catch (caught) {
      setError(caught)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog title={title} description={description} onClose={onClose} busy={busy}>
      {error && <Failure error={error} />}
      <footer className="dialog-actions">
        <Button type="button" onClick={onClose} disabled={busy}>Cancel</Button>
        <Button type="button" variant="danger" busy={busy} onClick={confirm}>{action}</Button>
      </footer>
    </Dialog>
  )
}
