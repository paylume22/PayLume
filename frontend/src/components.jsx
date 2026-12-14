import { cloneElement, useId, useState } from 'react'

export const formValues = (event) => Object.fromEntries(new FormData(event.currentTarget))

export function Field({ label, children, ...props }) {
  const id = useId()
  return <div className="field">
    <label htmlFor={id}>{label}</label>
    {children ? cloneElement(children, { id }) : <input required id={id} {...props} />}
  </div>
}

export function ActionForm({ children, onSave, button, className = '', onSuccess, successMessage = 'Saved.' }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [saved, setSaved] = useState(false)

  async function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    const values = formValues(event)
    setBusy(true)
    setError('')
    setSaved(false)
    try {
      const result = await onSave(values)
      form.reset()
      setSaved(true)
      onSuccess?.(result)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  return <form className={className} onSubmit={submit}>
    <fieldset disabled={busy}>
      {children}
      <div className="form-actions"><button className="primary">{busy ? 'Working…' : button}</button></div>
    </fieldset>
    {error && <p className="feedback error" role="alert">{error}</p>}
    {saved && <p className="feedback success" role="status">{successMessage}</p>}
  </form>
}

export function Panel({ title, description, children }) {
  return <section className="panel">
    <div className="panel-heading"><h2>{title}</h2>{description && <p>{description}</p>}</div>
    {children}
  </section>
}

export function Table({ headings, rows, empty }) {
  if (!rows.length) return <p className="empty">{empty}</p>
  return <div className="table-scroll"><table>
    <thead><tr>{headings.map((heading) => <th key={heading} scope="col">{heading}</th>)}</tr></thead>
    <tbody>{rows.map(({ id, cells }) => <tr key={id}>{cells.map((cell, index) => <td key={index}>{cell}</td>)}</tr>)}</tbody>
  </table></div>
}

export function SetupLinkCard({ url, email, offerLetterDocumentId }) {
  const [copied, setCopied] = useState(false)
  if (!url) return null
  const fullUrl = new URL(url, window.location.origin).toString()
  async function copyLink() {
    try {
      await navigator.clipboard.writeText(fullUrl)
      setCopied(true)
    } catch {
      setCopied(false)
    }
  }
  return <div className="setup-link-card">
    <div><strong>{email || 'Account setup link'}</strong><p className="muted">Share this one-time link with the team member so they can set a password. It expires in 30 minutes.{offerLetterDocumentId ? ' The offer letter was generated from the onboarding details.' : ''}</p></div>
    <input aria-label={`Setup link for ${email || 'team member'}`} readOnly value={fullUrl} onFocus={(event) => event.target.select()} />
    <div className="setup-link-actions"><button type="button" className="secondary" onClick={copyLink}>{copied ? 'Copied' : 'Copy link'}</button>
      {offerLetterDocumentId && <a className="secondary setup-offer-download" href={`/api/documents/${offerLetterDocumentId}`}>Download offer letter</a>}</div>
  </div>
}
