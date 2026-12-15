import { cloneElement, useId, useRef, useState } from 'react'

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
  const [copyResult, setCopyResult] = useState(null)
  const linkInput = useRef(null)
  if (!url && !offerLetterDocumentId) return null
  const fullUrl = url ? new URL(url, window.location.origin).toString() : ''
  const result = copyResult?.url === fullUrl ? copyResult.message : null
  async function copyLink() {
    try {
      await navigator.clipboard.writeText(fullUrl)
      setCopyResult({ url: fullUrl, message: 'Setup link copied.' })
    } catch {
      linkInput.current.focus()
      linkInput.current.select()
      setCopyResult({ url: fullUrl, message: 'Copy the selected link to share it.' })
    }
  }
  return <div className={`setup-link-card ${url ? '' : 'offer-only'}`}>
    <div className="setup-link-heading">
      <div><strong>{url ? 'Account setup link' : 'Offer letter ready'}</strong>{email && <small>{email}</small>}</div>
      {url && <span className="setup-link-expiry">Expires in 30 minutes</span>}
    </div>
    <p>{url ? 'Share the link directly with the team member so they can set a password.' : 'Record the employee’s acceptance from their employee record to generate an account setup link.'}</p>
    {url && <div className="setup-link-actions">
      <input ref={linkInput} aria-label={`Setup link for ${email || 'team member'}`} readOnly value={fullUrl} onFocus={(event) => event.target.select()} />
      <button type="button" className="secondary" onClick={copyLink}>Copy link</button>
    </div>}
    {result && <p className="setup-link-result" role="status">{result}</p>}
    {offerLetterDocumentId && <OfferLetterDownload id={offerLetterDocumentId} detail="Saved to the employee’s documents." />}
  </div>
}

export function OfferLetterDownload({ id, detail, actionLabel = 'Download offer letter' }) {
  return <div className="offer-letter-row">
    <span className="offer-letter-icon" aria-hidden="true">PDF</span>
    <div className="offer-letter-file"><strong>Offer letter</strong>{detail && <small>{detail}</small>}</div>
    <a className="offer-letter-action" href={`/api/documents/${id}`}><span aria-hidden="true">↓</span> {actionLabel}</a>
  </div>
}
