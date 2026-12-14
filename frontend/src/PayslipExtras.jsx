import { useEffect, useState } from 'react'
import { api } from './api.js'
import { Field, Panel } from './components.jsx'

const timestamp = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })

export function PayslipDownload({ id, settlement = false }) {
  const path = settlement ? 'settlement-payslips' : 'payslips'
  return <a className="payslip-pdf-link" href={`/api/payroll/${path}/${encodeURIComponent(id)}/pdf`}>Download PDF</a>
}

export function PayslipSummary({ slips }) {
  const currentYear = new Date().getFullYear()
  const years = [...new Set([currentYear, ...slips.map((slip) => slip.periodYear)])].sort((a, b) => b - a)
  const [year, setYear] = useState(currentYear)
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    api(`/payroll/my-payslips/summary?year=${year}`).then((data) => { if (active) setResult(data) })
      .catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [year])

  return <Panel title="Year-to-date pay" description="Paid monthly payslips by calendar year. Final settlements are listed separately.">
    <div className="panel-form">
      <Field label="Calendar year">
        <select value={year} onChange={(event) => { setResult(null); setError(''); setYear(Number(event.target.value)) }}>
          {years.map((value) => <option key={value} value={value}>{value}</option>)}
        </select>
      </Field>
      {error && <p className="feedback error" role="alert">{error}</p>}
      {result?.length === 0 && <p className="muted">No paid months for {year}.</p>}
      {result?.map((total) => {
        const money = new Intl.NumberFormat(undefined, { style: 'currency', currency: total.currency })
        return <dl className="pay-summary" key={total.currency}>
          {[
            ['Paid months', total.paidMonths], ['Gross pay', money.format(total.grossPay)],
            ['Deductions', money.format(total.deductions)], ['Adjustments', money.format(total.adjustments)],
            ['Net pay', money.format(total.netPay)],
          ].map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}
        </dl>
      })}
    </div>
  </Panel>
}

export function PayrollInbox({ openPayslips }) {
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [revision, setRevision] = useState(0)
  const unread = items.filter((item) => !item.readAt).length

  useEffect(() => {
    let active = true
    api('/payroll/notifications').then((data) => { if (active) { setItems(data); setError('') } })
      .catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [revision])

  async function open(item, details) {
    setBusy(true)
    try {
      if (!item.readAt) {
        await api(`/payroll/notifications/${item.documentType}/${item.documentId}/read`, { method: 'PUT' })
        setItems((current) => current.map((notification) =>
          notification.documentId === item.documentId && notification.documentType === item.documentType
            ? { ...notification, readAt: new Date().toISOString() } : notification))
      }
      details.open = false
      openPayslips(item)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  return <details className="payroll-inbox" onToggle={(event) => {
    if (event.currentTarget.open) setRevision((value) => value + 1)
  }}>
    <summary>Notifications {unread > 0 && <span className="badge pending" aria-label={`${unread} unread`}>{unread}</span>}</summary>
    <div className="payroll-inbox-list">
      {error && <p role="alert">{error}</p>}
      {!error && !items.length && <p>No payroll notifications.</p>}
      {items.map((item) => <button type="button" disabled={busy} key={`${item.documentType}:${item.documentId}`}
        onClick={(event) => open(item, event.currentTarget.closest('details'))}>
        <strong>{item.label}</strong><small>{timestamp.format(new Date(item.createdAt))}{!item.readAt && ' · Unread'}</small>
      </button>)}
    </div>
  </details>
}
