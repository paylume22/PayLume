import { cloneElement, useCallback, useEffect, useId, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api } from './api.js'
import Calendar from './Calendar.jsx'
import './styles.css'

const roleNames = { OWNER: 'Platform owner', COMPANY_ADMIN: 'Company Owner', MANAGER: 'Manager', EMPLOYEE: 'Employee' }
const routes = {
  overview: ['◈', 'Overview'],
  holidays: ['▦', 'Calendar'],
  'leave-types': ['◫', 'Leave types'],
  leave: ['◷', 'My leave'],
  reviews: ['✓', 'Approvals'],
  people: ['◎', 'People'],
  organization: ['▥', 'Organization'],
  'leave-policies': ['◧', 'Leave policies'],
  profile: ['◉', 'My profile'],
  documents: ['▧', 'My documents'],
  balances: ['◫', 'Leave balances'],
  growth: ['✦', 'Growth & reviews'],
  audit: ['≡', 'Audit log'],
  companies: ['▤', 'Companies'],
  account: ['⚙', 'Account'],
}
const sections = {
  OWNER: ['companies'],
  COMPANY_ADMIN: ['holidays', 'reviews', 'people', 'audit'],
  MANAGER: ['holidays', 'leave', 'reviews'],
  EMPLOYEE: ['holidays', 'leave'],
}
const dateFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeZone: 'UTC' })
const auditTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })
const auditActions = {
  COMPANY_REGISTERED: 'Company registered',
  ACCOUNT_CREATED: 'Account created',
  EMPLOYEE_ONBOARDING_STARTED: 'Employee onboarding started',
  EMPLOYEE_UPDATED: 'Employee updated',
  EMPLOYEE_ACTIVATED: 'Employee activated',
  EMPLOYEE_OFFBOARDED: 'Employee offboarded',
  MANAGER_CHANGED: 'Reporting manager changed',
  HOLIDAY_ADDED: 'Holiday published',
  HOLIDAY_UPDATED: 'Holiday edited',
  HOLIDAY_REMOVED: 'Holiday removed',
  LEAVE_TYPE_ADDED: 'Leave type added',
}
const formatDate = (value) => dateFormat.format(new Date(`${value}T00:00:00Z`))
const statusLabel = (value) => value[0] + value.slice(1).toLowerCase()
const formValues = (event) => Object.fromEntries(new FormData(event.currentTarget))
const localToday = () => {
  const now = new Date()
  return [now.getFullYear(), now.getMonth() + 1, now.getDate()].map((value) => String(value).padStart(2, '0')).join('-')
}

function Brand() {
  return <div className="brand"><span className="brand-mark" aria-hidden="true">P</span><span>PayLume<span className="brand-sub"> HR</span></span></div>
}

function Field({ label, children, ...props }) {
  const id = useId()
  return <div className="field">
    <label htmlFor={id}>{label}</label>
    {children ? cloneElement(children, { id }) : <input required id={id} {...props} />}
  </div>
}

function PasswordField({ label = 'Password', name = 'password', existing = false }) {
  return <Field label={label} name={name} type="password" minLength={existing ? undefined : 12} maxLength={72}
    autoComplete={existing ? 'current-password' : 'new-password'} />
}

function ActionForm({ children, onSave, button, className = '', onSuccess, successMessage = 'Saved.' }) {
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
      await onSave(values)
      form.reset()
      setSaved(true)
      onSuccess?.()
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

function Auth({ onLogin }) {
  const [mode, setMode] = useState(() => new URLSearchParams(window.location.search).has('reset') ? 'reset' : 'login')
  const [notice, setNotice] = useState('')
  const register = mode === 'register'
  const resetToken = new URLSearchParams(window.location.search).get('reset') || ''
  const title = register ? 'Register your company' : mode === 'forgot' ? 'Reset your password' : mode === 'reset' ? 'Choose a new password' : 'Sign in'
  const description = register ? 'Create your company workspace and become its Company Owner.'
    : mode === 'forgot' ? 'Enter your work email and we’ll send a reset link if an active company account matches it.'
      : mode === 'reset' ? 'Choose a new password for your PayLume account.' : 'Use your work email to access your workspace.'

  function backToLogin() {
    setMode('login')
    setNotice('')
    if (window.location.search) window.history.replaceState({}, '', window.location.pathname)
  }

  return <main className="auth">
    <section className="auth-brand">
      <Brand />
      <div className="auth-title"><span className="eyebrow">EMPLOYEE LEAVE MANAGEMENT</span>
        <h1>Time off, in one place.</h1>
        <p>Keep company holidays, leave requests, and manager approvals in one workspace.</p>
      </div>
      <div className="auth-art" aria-hidden="true" />
    </section>
    <section className="auth-form">
      <div className="auth-card">
        <h2>{title}</h2>
        <p className="muted">{description}</p>
        {notice && <p className="feedback success" role="status">{notice}</p>}
        <ActionForm key={mode} button={register ? 'Create workspace' : mode === 'forgot' ? 'Send reset link' : mode === 'reset' ? 'Reset password' : 'Sign in'}
          successMessage={mode === 'forgot' ? 'If an active company account matches that email, a password reset link will be sent.' : 'Saved.'}
          onSuccess={mode === 'reset' ? () => { backToLogin(); setNotice('Your password was reset. Sign in with the new password.') } : undefined}
          onSave={async (values) => {
            if (mode === 'forgot') {
              await api('/password/forgot', { method: 'POST', body: { email: values.email.trim() } })
              return
            }
            if (mode === 'reset') {
              await api('/password/reset', { method: 'POST', body: { token: resetToken, replacement: values.replacement } })
              return
            }
            if (register) await api('/register', { method: 'POST', body: {
              ...values,
              termsAccepted: values.termsAccepted === 'on',
              privacyAccepted: values.privacyAccepted === 'on',
            } })
            const body = new URLSearchParams({ email: values.email.trim(), password: values.password })
            await api('/login', { method: 'POST', body })
            onLogin(await api('/me'))
          }}>
          {register && <><Field label="Company name" name="company" maxLength={120} autoComplete="organization" />
            <Field label="Your name" name="name" maxLength={120} autoComplete="name" /></>}
          {mode !== 'reset' && <Field label="Work email" name="email" type="email" maxLength={254} autoComplete="username" />}
          {mode === 'reset' && <input type="hidden" name="token" value={resetToken} />}
          {mode !== 'forgot' && <PasswordField label={mode === 'reset' ? 'New password' : 'Password'} name={mode === 'reset' ? 'replacement' : 'password'} existing={!register && mode !== 'reset'} />}
          {(register || mode === 'reset') && <small className="muted">Use at least 12 characters.</small>}
          {register && <>
            <PasswordField label="Confirm password" name="passwordConfirmation" />
            <div className="consent-list">
              <label><input type="checkbox" name="termsAccepted" required /><span>I agree to the <a href="/terms.html" target="_blank" rel="noreferrer">draft Terms of Service</a>.</span></label>
              <label><input type="checkbox" name="privacyAccepted" required /><span>I have read the <a href="/privacy.html" target="_blank" rel="noreferrer">draft Privacy Policy</a>.</span></label>
            </div>
          </>}
        </ActionForm>
        {mode === 'login' && <button className="text-button auth-toggle" onClick={() => { setMode('forgot'); setNotice('') }}>Forgot password?</button>}
        <button className="text-button auth-toggle" onClick={() => {
          if (mode !== 'login' && mode !== 'register') backToLogin()
          else { setMode(register ? 'login' : 'register'); setNotice('') }
        }}>
          {mode === 'register' ? 'Back to sign in' : mode === 'login' ? 'Register a company' : 'Back to sign in'}
        </button>
      </div>
    </section>
  </main>
}

function Panel({ title, description, children }) {
  return <section className="panel">
    <div className="panel-heading"><h2>{title}</h2>{description && <p>{description}</p>}</div>
    {children}
  </section>
}

function Table({ headings, rows, empty }) {
  if (!rows.length) return <p className="empty">{empty}</p>
  return <div className="table-scroll"><table>
    <thead><tr>{headings.map((heading) => <th key={heading} scope="col">{heading}</th>)}</tr></thead>
    <tbody>{rows.map(({ id, cells }) => <tr key={id}>{cells.map((cell, index) => <td key={index}>{cell}</td>)}</tr>)}</tbody>
  </table></div>
}

function LeaveTable({ list, reviewing = false }) {
  return <Table headings={[reviewing ? 'Employee' : 'Reviewer', 'Leave type', 'Dates', 'Status', 'Decision note']}
    empty={reviewing ? 'No completed decisions.' : 'You haven’t submitted a leave request yet.'}
    rows={list.map((item) => ({ id: item.id, cells: [
      reviewing ? item.employeeName : item.reviewerName, <>{item.typeName}<small className="cell-detail">{item.paid ? 'Paid' : 'Unpaid'}</small></>, dateRange(item),
      <span className={`badge ${item.status.toLowerCase()}`}>{statusLabel(item.status)}</span>,
      item.reviewNote || '—',
    ] }))} />
}

function dateRange(item) {
  return item.start === item.end ? formatDate(item.start) : `${formatDate(item.start)} – ${formatDate(item.end)}`
}

const pagePaths = {
  holidays: '/holidays', leave: '/leave', reviews: '/reviews', people: '/people', companies: '/companies',
  audit: '/audit', me: '/me',
  'leave-types': '/leave-types',
  organization: '/organization', 'leave-policies': '/leave-policies',
  profile: '/employee-profile', 'employee-documents': '/employee-documents',
  'employee-balances': '/employee-balances', 'employee-goals': '/employee-goals',
  'employee-reviews': '/employee-reviews', 'employee-development': '/employee-development',
  'employment-history': '/employment-history',
  documents: '/employee-documents', balances: '/employee-balances',
}

function DashboardStat({ icon, label, value, detail, onClick }) {
  return <button className="dashboard-stat" onClick={onClick}>
    <span className="dashboard-stat-top"><span className="dashboard-icon" aria-hidden="true">{icon}</span><span className="dashboard-stat-label">{label}</span></span>
    <strong>{value}</strong><span className="dashboard-stat-detail">{detail}</span>
  </button>
}

function Overview({ user, data, navigate, onRequest }) {
  const today = localToday()
  const now = new Date()
  const hour = now.getHours()
  const greeting = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening'
  const upcomingHolidays = (data.holidays || []).filter((day) => day.date >= today).sort((a, b) => a.date.localeCompare(b.date)).slice(0, 4)
  const pendingLeave = (data.leave || []).filter((item) => item.status === 'PENDING')
  const pendingReviews = (data.reviews || []).filter((item) => item.status === 'PENDING')

  if (user.role === 'COMPANY_ADMIN') {
    const people = data.people || []
    const activeCount = people.filter((person) => person.employmentStatus === 'ACTIVE').length
    const onboardingCount = people.filter((person) => person.employmentStatus === 'ONBOARDING').length
    const leaveCount = people.filter((person) => person.employmentStatus === 'ON_LEAVE').length
    const workforce = [
      ['Active', activeCount, 'active'], ['Onboarding', onboardingCount, 'onboarding'], ['On leave', leaveCount, 'on-leave'],
      ['Offboarded', people.filter((person) => person.employmentStatus === 'OFFBOARDED').length, 'offboarded'],
    ]
    const maxPeople = Math.max(1, ...workforce.map(([, count]) => count))
    return <div className="dashboard">
      <section className="dashboard-hero company-hero">
        <div><span className="eyebrow">{user.companyName || 'COMPANY WORKSPACE'}</span>
          <h2>{greeting}, {user.name.split(' ')[0]}.</h2>
          <p>Your people, approvals, and workplace activity at a glance.</p>
          <div className="dashboard-hero-actions"><button className="primary" onClick={() => navigate('people')}>Manage team</button>
            <button className="hero-secondary" onClick={() => navigate('reviews')}>Review requests{pendingReviews.length ? ` · ${pendingReviews.length}` : ''}</button></div>
        </div>
        <div className="hero-mark" aria-hidden="true"><span>✳</span><i /><i /><i /></div>
      </section>

      <section className="dashboard-stats" aria-label="Workforce overview">
        <DashboardStat icon="◎" label="People" value={people.length} detail="Employee records" onClick={() => navigate('people')} />
        <DashboardStat icon="↗" label="Onboarding" value={onboardingCount} detail="In progress" onClick={() => navigate('people')} />
        <DashboardStat icon="✓" label="Approvals" value={pendingReviews.length} detail="Need your attention" onClick={() => navigate('reviews')} />
        <DashboardStat icon="▦" label="Upcoming holidays" value={upcomingHolidays.length} detail="On the calendar" onClick={() => navigate('holidays')} />
      </section>

      <div className="dashboard-grid">
        <Panel title="Needs attention" description="Items that may need a follow up.">
          {pendingReviews.length ? <div className="dashboard-list">{pendingReviews.slice(0, 4).map((item) => <button className="dashboard-list-item" key={item.id} onClick={() => navigate('reviews')}>
            <span className="list-avatar">{Array.from(item.employeeName || '?')[0]}</span><span><strong>{item.employeeName}</strong><small>{item.typeName} · {dateRange(item)}</small></span><span className="list-arrow">›</span>
          </button>)}</div> : <p className="dashboard-empty">You’re all caught up on approvals.</p>}
          {onboardingCount > 0 && <button className="dashboard-callout" onClick={() => navigate('people')}><span className="callout-icon">↗</span><span><strong>{onboardingCount} teammate{onboardingCount === 1 ? '' : 's'} in onboarding</strong><small>Review profiles and onboarding progress</small></span><span className="list-arrow">›</span></button>}
        </Panel>
        <Panel title="Workforce" description="Current employment status across your company.">
          <div className="workforce-bars">{workforce.map(([label, count, kind]) => <div className="workforce-row" key={label}>
            <div><span>{label}</span><strong>{count}</strong></div><span className="bar-track"><i className={`bar-fill ${kind}`} style={{ width: `${Math.max(count ? 7 : 0, count / maxPeople * 100)}%` }} /></span>
          </div>)}</div>
          <button className="inline-link" onClick={() => navigate('people')}>Open team directory <span>→</span></button>
        </Panel>
        <Panel title="Coming up" description="Next company holidays.">
          {upcomingHolidays.length ? <div className="dashboard-list">{upcomingHolidays.map((day) => <div className="dashboard-list-item static" key={day.id}>
            <span className="date-tile"><strong>{new Date(`${day.date}T00:00:00Z`).getUTCDate()}</strong><small>{new Intl.DateTimeFormat(undefined, { month: 'short', timeZone: 'UTC' }).format(new Date(`${day.date}T00:00:00Z`))}</small></span><span><strong>{day.name}</strong><small>{formatDate(day.date)}</small></span>
          </div>)}</div> : <p className="dashboard-empty">No upcoming holidays yet. Add your company calendar.</p>}
          <button className="inline-link" onClick={() => navigate('holidays')}>View calendar <span>→</span></button>
        </Panel>
        <Panel title="Quick access" description="Jump into the tools you use to run your team.">
          <div className="dashboard-shortcuts">{[
            ['Organization', 'organization', '▥'], ['Leave policies', 'leave-policies', '◧'], ['Company audit log', 'audit', '≡'],
          ].map(([label, route, icon]) => <button key={route} onClick={() => navigate(route)}><span>{icon}</span>{label}<b>→</b></button>)}</div>
        </Panel>
      </div>
    </div>
  }

  if (user.role === 'OWNER') return <div className="dashboard">
    <section className="dashboard-hero company-hero"><div><span className="eyebrow">PAYLUME PLATFORM</span><h2>{greeting}, {user.name.split(' ')[0]}.</h2><p>Monitor company workspaces across the platform.</p>
      <div className="dashboard-hero-actions"><button className="primary" onClick={() => navigate('companies')}>View companies</button></div></div><div className="hero-mark" aria-hidden="true"><span>✳</span><i /><i /><i /></div></section>
    <section className="dashboard-stats"><DashboardStat icon="▤" label="Companies" value={(data.companies || []).length} detail="Registered workspaces" onClick={() => navigate('companies')} /></section>
    <Panel title="Recently registered companies"><Table headings={['Company', 'Registered on', 'Members']} empty="No companies have registered yet."
      rows={(data.companies || []).slice(0, 5).map((company) => ({ id: company.id, cells: [company.name, formatDate(company.createdOn), company.peopleCount] }))} /></Panel>
  </div>

  const balances = data.balances || []
  const totalAvailable = balances.reduce((sum, item) => sum + Number(item.available || 0), 0)
  const status = user.employmentStatus === 'ON_LEAVE' ? 'Currently on leave' : user.employmentStatus === 'ONBOARDING' ? 'Onboarding' : 'Active team member'
  const activeRequests = (data.leave || []).filter((item) => item.status === 'PENDING' || item.status === 'APPROVED').slice(0, 4)
  return <div className="dashboard">
    <section className="dashboard-hero employee-hero"><div><span className="eyebrow">{user.companyName || 'YOUR WORKSPACE'}</span>
      <h2>{greeting}, {user.name.split(' ')[0]}.</h2><p>{status}. Here’s your personal workspace at a glance.</p>
      <div className="dashboard-hero-actions"><button className="primary" disabled={user.employmentStatus !== 'ACTIVE'} onClick={() => onRequest(today)}>Request time off</button>
        <button className="hero-secondary" onClick={() => navigate('profile')}>View my profile</button></div>
    </div><div className="hero-mark employee-mark" aria-hidden="true"><span>✦</span><i /><i /><i /></div></section>

    <section className="dashboard-stats" aria-label="Your overview">
      <DashboardStat icon="◷" label="Pending requests" value={pendingLeave.length} detail="Waiting for a decision" onClick={() => navigate('leave')} />
      <DashboardStat icon="◫" label="Available leave" value={Number.isInteger(totalAvailable) ? totalAvailable : totalAvailable.toFixed(1)} detail="Days across your policies" onClick={() => navigate('balances')} />
      <DashboardStat icon="▦" label="Next holiday" value={upcomingHolidays[0] ? formatDate(upcomingHolidays[0].date) : '—'} detail={upcomingHolidays[0]?.name || 'Nothing scheduled'} onClick={() => navigate('holidays')} />
      {user.role === 'MANAGER' && <DashboardStat icon="✓" label="To review" value={pendingReviews.length} detail="Team requests" onClick={() => navigate('reviews')} />}
    </section>

    <div className="dashboard-grid employee-grid">
      <Panel title="My leave" description="Keep track of the requests you’ve submitted.">
        {activeRequests.length ? <div className="dashboard-list">{activeRequests.map((item) => <div className="dashboard-list-item static" key={item.id}>
          <span className={`request-mark ${item.status.toLowerCase()}`}>{item.status === 'APPROVED' ? '✓' : '…'}</span><span><strong>{item.typeName}</strong><small>{dateRange(item)}</small></span><span className={`badge ${item.status.toLowerCase()}`}>{statusLabel(item.status)}</span>
        </div>)}</div> : <p className="dashboard-empty">No active leave requests. Your recent requests will appear here.</p>}
        <button className="inline-link" onClick={() => navigate('leave')}>View all leave <span>→</span></button>
      </Panel>
      <Panel title="Your leave balance" description="Available days across your leave policies.">
        {balances.length ? <div className="balance-summary">{balances.slice(0, 4).map((balance) => <div key={balance.leaveTypeId}><span>{balance.name}</span><strong>{Number(balance.available).toFixed(Number(balance.available) % 1 ? 1 : 0)} <small>days</small></strong><span className="balance-track"><i style={{ width: `${Math.min(100, Math.max(0, Number(balance.available) / Math.max(1, Number(balance.accrued)) * 100))}%` }} /></span></div>)}</div>
          : <p className="dashboard-empty">Your leave balance will appear once your company sets up leave policies.</p>}
        <button className="inline-link" onClick={() => navigate('balances')}>View balances <span>→</span></button>
      </Panel>
      {user.role === 'MANAGER' && <Panel title="Team requests" description="Requests waiting for your review.">
        {pendingReviews.length ? <div className="dashboard-list">{pendingReviews.slice(0, 3).map((item) => <button className="dashboard-list-item" key={item.id} onClick={() => navigate('reviews')}><span className="list-avatar">{Array.from(item.employeeName || '?')[0]}</span><span><strong>{item.employeeName}</strong><small>{item.typeName} · {dateRange(item)}</small></span><span className="list-arrow">›</span></button>)}</div> : <p className="dashboard-empty">No team requests need your attention.</p>}
        <button className="inline-link" onClick={() => navigate('reviews')}>Open approvals <span>→</span></button>
      </Panel>}
      <Panel title="Quick access" description="Your everyday employee tools.">
        <div className="dashboard-shortcuts">{[
          ['My profile', 'profile', '◉'], ['My documents', 'documents', '▧'], ['Goals & development', 'growth', '✦'],
        ].map(([label, route, icon]) => <button key={route} onClick={() => navigate(route)}><span>{icon}</span>{label}<b>→</b></button>)}</div>
      </Panel>
    </div>
    {data.holidays && <Calendar holidays={data.holidays} leave={data.leave} today={today}
      canRequest={Boolean(data.leave) && user.employmentStatus === 'ACTIVE'} onRequest={onRequest} />}
  </div>
}

function Holidays({ list, leave, editable, canRequest, refresh, onRequest }) {
  const currentYear = localToday().slice(0, 4)
  const [year, setYear] = useState(currentYear)
  const [error, setError] = useState('')
  const [changing, setChanging] = useState(false)
  const [editing, setEditing] = useState(null)
  const years = [...new Set([currentYear, ...list.map((day) => day.date.slice(0, 4))])].sort()
  const selected = years.includes(year) ? year : currentYear

  async function remove(day) {
    if (!window.confirm(`Remove ${day.name} from the company holiday calendar?`)) return
    setError('')
    setChanging(true)
    try {
      await api(`/holidays/${day.id}`, { method: 'DELETE' })
      refresh()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setChanging(false)
    }
  }

  return <>
    <Calendar holidays={list} leave={leave} today={localToday()} canRequest={canRequest} onRequest={onRequest} />
    {editable && <Panel title={editing ? 'Edit holiday' : 'Publish a holiday'}>
      <ActionForm key={editing?.id || 'new'} className="panel-form" button={editing ? 'Save changes' : 'Add holiday'}
        onSave={async (body) => {
          await api(editing ? `/holidays/${editing.id}` : '/holidays', { method: editing ? 'PATCH' : 'POST', body })
          setYear(body.date.slice(0, 4))
        }}
        onSuccess={() => { setEditing(null); refresh() }}>
        <div className="form-grid">
          <Field label="Holiday name" name="name" maxLength={120} defaultValue={editing?.name} autoFocus={Boolean(editing)} />
          <Field label="Date" name="date" type="date" defaultValue={editing?.date} />
        </div>
        {editing && <button type="button" className="text-button" onClick={() => setEditing(null)}>Cancel edit</button>}
      </ActionForm>
    </Panel>}
    <Panel title="Company holiday calendar">
      <div className="filter"><Field label="Year"><select value={selected} onChange={(event) => setYear(event.target.value)}>
        {years.map((option) => <option key={option}>{option}</option>)}
      </select></Field></div>
      {error && <p className="feedback error panel-inset" role="alert">{error}</p>}
      <Table headings={editable ? ['Holiday', 'Date', 'Action'] : ['Holiday', 'Date']} empty={`No holidays published for ${selected}.`}
        rows={list.filter((day) => day.date.startsWith(selected)).map((day) => ({ id: day.id, cells: editable
          ? [day.name, formatDate(day.date), <div className="row-actions">
            <button className="text-button" aria-label={`Edit ${day.name}`} onClick={() => setEditing(day)}>Edit</button>
            <button className="text-button danger" aria-label={`Remove ${day.name}`} disabled={changing} onClick={() => remove(day)}>Remove</button>
          </div>]
          : [day.name, formatDate(day.date)] }))} />
    </Panel>
  </>
}

function EmployeeRecord({ employee, managers, close, refreshPeople }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const refresh = () => setRevision((value) => value + 1)
  useEffect(() => {
    let active = true
    const id = employee.id
    Promise.all([
      api(`/people/${id}/profile`), api(`/people/${id}/tasks`), api(`/people/${id}/documents`),
      api(`/people/${id}/balances`), api(`/people/${id}/goals`), api(`/people/${id}/reviews`),
      api(`/people/${id}/development`), api(`/people/${id}/history`), api(`/people/${id}/absences`), api('/organization'), api('/leave-types'),
    ]).then(([profile, tasks, documents, balances, goals, reviews, development, history, absences, organization, types]) => {
      if (active) { setData({ profile, tasks, documents, balances, goals, reviews, development, history, absences, organization, types }); setError('') }
    }).catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [employee.id, revision])
  if (error) return <Panel title={`HR record · ${employee.name}`}><p className="feedback error" role="alert">{error}</p><button className="secondary" onClick={close}>Back to directory</button></Panel>
  if (!data) return <p role="status" className="muted">Loading employee record…</p>
  const { profile, organization, types } = data
  return <>
    <div className="record-toolbar"><button className="secondary" onClick={close}>← Team directory</button><span className={`badge employee-${employee.employmentStatus.toLowerCase()}`}>{employee.employmentStatus.replace('_', ' ')}</span></div>
    <Panel title={`Employee record · ${employee.name}`} description={`${employee.jobTitle || 'Employee'} · ${employee.email}`}>
      <dl className="profile-details"><div><dt>Reports to</dt><dd>{employee.managerName || '—'}</dd></div><div><dt>Start date</dt><dd>{employee.startDate ? formatDate(employee.startDate) : '—'}</dd></div>
        <div><dt>Offboarded</dt><dd>{employee.endDate ? formatDate(employee.endDate) : '—'}</dd></div><div><dt>Reason</dt><dd>{employee.offboardingReason || '—'}</dd></div></dl>
      <ActionForm className="panel-form" button="Save employee record" onSuccess={refresh}
        onSave={(body) => api(`/people/${employee.id}/profile`, { method: 'PATCH', body: { ...body,
          departmentId: body.departmentId || null, teamId: body.teamId || null, locationId: body.locationId || null,
          probationEndDate: body.probationEndDate || null, salaryAmount: body.salaryAmount ? Number(body.salaryAmount) : null } })}>
        <div className="form-grid">
          <Field label="Employment type"><select name="employmentType" defaultValue={profile.employmentType || 'FULL_TIME'}>{['FULL_TIME','PART_TIME','CONTRACTOR','INTERN','TEMPORARY'].map((type) => <option key={type} value={type}>{type.replace('_',' ')}</option>)}</select></Field>
          <Field label="Department"><select name="departmentId" defaultValue={profile.departmentId || ''}><option value="">None</option>{organization.departments.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
          <Field label="Team"><select name="teamId" defaultValue={profile.teamId || ''}><option value="">None</option>{organization.teams.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
          <Field label="Location"><select name="locationId" defaultValue={profile.locationId || ''}><option value="">None</option>{organization.locations.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
          <Field label="Probation ends" name="probationEndDate" type="date" defaultValue={profile.probationEndDate || ''} required={false} />
          <Field label="Salary" name="salaryAmount" type="number" min="0" step="0.01" defaultValue={profile.salaryAmount ?? ''} required={false} />
          <Field label="Currency" name="salaryCurrency" maxLength={3} defaultValue={profile.salaryCurrency || ''} required={false} />
          <Field label="Pay frequency" name="payFrequency" maxLength={20} defaultValue={profile.payFrequency || ''} placeholder="Monthly / hourly" required={false} />
          <Field label="Personal email" name="personalEmail" type="email" maxLength={254} defaultValue={profile.personalEmail || ''} required={false} />
          <Field label="Phone" name="phone" type="tel" maxLength={40} defaultValue={profile.phone || ''} required={false} />
          <Field label="Emergency contact" name="emergencyContactName" maxLength={120} defaultValue={profile.emergencyContactName || ''} required={false} />
          <Field label="Emergency phone" name="emergencyContactPhone" type="tel" maxLength={40} defaultValue={profile.emergencyContactPhone || ''} required={false} />
        </div>
        <Field label="Address" name="address" maxLength={500} defaultValue={profile.address || ''} required={false} />
      </ActionForm>
    </Panel>
    {employee.employmentStatus === 'ACTIVE' && <Panel title="Leave of absence" description="Record an extended absence separately from day-to-day leave requests.">
      <ActionForm className="panel-form" button="Start leave of absence" onSuccess={refresh}
        onSave={(body) => api(`/people/${employee.id}/lifecycle`, { method: 'PATCH', body: { ...body, status: 'ON_LEAVE' } })}>
        <div className="form-grid"><Field label="Absence starts" name="effectiveDate" type="date" defaultValue={localToday()} max={localToday()} />
          <Field label="Planned return" name="returnDate" type="date" min={localToday()} /><Field label="Reason" name="reason" maxLength={500} /></div>
      </ActionForm>
    </Panel>}
    {employee.employmentStatus === 'ON_LEAVE' && <Panel title="Return from leave of absence">
      <ActionForm className="panel-form" button="Mark returned" onSuccess={refresh}
        onSave={(body) => api(`/people/${employee.id}/lifecycle`, { method: 'PATCH', body: { ...body, status: 'ACTIVE' } })}>
        <Field label="Return date" name="effectiveDate" type="date" defaultValue={localToday()} />
      </ActionForm>
    </Panel>}
    {employee.employmentStatus === 'OFFBOARDED' && <Panel title="Rehire employee" description="Rehiring preserves previous employment history and returns the account to onboarding.">
      <ActionForm className="panel-form" button="Start rehire" onSuccess={() => { refreshPeople(); close() }}
        onSave={(body) => api(`/people/${employee.id}/rehire`, { method: 'POST', body })}>
        <div className="form-grid"><Field label="New start date" name="startDate" type="date" defaultValue={localToday()} />
          <Field label="Job title" name="jobTitle" maxLength={120} /><Field label="Department" name="department" maxLength={120} />
          <Field label="Reporting manager"><select name="managerId" defaultValue="" required><option value="" disabled>Choose a manager</option>{managers.map((person) => <option value={person.id} key={person.id}>{person.name}</option>)}</select></Field>
        </div>
      </ActionForm>
    </Panel>}
    <Panel title="Onboarding checklist"><ActionForm className="panel-form" button="Add onboarding task" onSuccess={refresh}
      onSave={(body) => api(`/people/${employee.id}/tasks`, { method: 'POST', body: { ...body, dueDate: body.dueDate || null } })}>
      <div className="form-grid"><Field label="Task" name="title" maxLength={160} /><Field label="Due date" name="dueDate" type="date" required={false} /></div>
      <Field label="Instructions" name="description" maxLength={500} required={false} />
    </ActionForm><Table headings={['Task','Due','Completed','Action']} empty="No onboarding tasks."
      rows={data.tasks.map((task) => ({ id: task.id, cells: [<>{task.title}<small className="cell-detail">{task.description}</small></>, task.dueDate ? formatDate(task.dueDate) : '—', task.completedAt ? auditTime.format(new Date(task.completedAt)) : 'No',
        <button className="text-button" onClick={async () => { await api(`/people/${employee.id}/tasks/${task.id}`, { method: 'PATCH', body: { completed: !task.completedAt } }); refresh() }}>{task.completedAt ? 'Reopen' : 'Mark complete'}</button>] }))} />
    </Panel>
    <Panel title="Secure documents"><DocumentUpload employeeId={employee.id} refresh={refresh} />
      <Table headings={['File','Type','Retention','Download']} empty="No employee documents."
        rows={data.documents.map((doc) => ({ id: doc.id, cells: [doc.fileName, doc.category.replace('_',' '), doc.retentionUntil ? formatDate(doc.retentionUntil) : '—', <a href={`/api/documents/${doc.id}`}>Download</a>] }))} />
    </Panel>
    <Panel title="Leave balance"><ActionForm className="panel-form" button="Add balance adjustment" onSuccess={refresh}
      onSave={(body) => api(`/people/${employee.id}/balance-adjustments`, { method: 'POST', body: { ...body, days: Number(body.days) } })}>
      <div className="form-grid"><Field label="Leave type"><select name="leaveTypeId">{types.map((type) => <option key={type.id} value={type.id}>{type.name}</option>)}</select></Field>
        <Field label="Adjustment (days)" name="days" type="number" step="0.5" /><Field label="Reason" name="reason" maxLength={500} /></div>
    </ActionForm><Table headings={['Leave type','Accrued','Used','Adjustments','Available']} empty="No policies configured."
      rows={data.balances.map((item) => ({ id: item.leaveTypeId, cells: [item.name,item.accrued,item.used,item.adjustment,item.available] }))} /></Panel>
    <Panel title="Goals"><ActionForm className="panel-form" button="Add goal" onSuccess={refresh} onSave={(body) => api(`/people/${employee.id}/goals`, { method: 'POST', body: { ...body, dueDate: body.dueDate || null } })}>
      <div className="form-grid"><Field label="Goal" name="title" maxLength={160} /><Field label="Due date" name="dueDate" type="date" required={false} /></div><Field label="Description" name="description" maxLength={1000} required={false} />
    </ActionForm><Table headings={['Goal','Due','Status']} empty="No goals set." rows={data.goals.map((goal) => ({ id: goal.id, cells: [goal.title, goal.dueDate ? formatDate(goal.dueDate) : '—',
      <select aria-label={`Status for ${goal.title}`} value={goal.status} onChange={async (event) => { await api(`/people/${employee.id}/goals/${goal.id}`, { method: 'PATCH', body: { status: event.target.value } }); refresh() }}>
        <option value="OPEN">Open</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETE">Complete</option>
      </select>] }))} /></Panel>
    <Panel title="Performance reviews"><ActionForm className="panel-form" button="Record review" onSuccess={refresh} onSave={(body) => api(`/people/${employee.id}/reviews`, { method: 'POST', body: { ...body, rating: body.rating ? Number(body.rating) : null } })}>
      <div className="form-grid"><Field label="Period start" name="periodStart" type="date" /><Field label="Period end" name="periodEnd" type="date" /><Field label="Rating (0–5)" name="rating" type="number" min="0" max="5" step="0.1" required={false} /></div>
      <Field label="Summary" name="summary" maxLength={2000} />
    </ActionForm><Table headings={['Period','Reviewer','Rating','Summary']} empty="No reviews." rows={data.reviews.map((review) => ({ id: review.id, cells: [`${formatDate(review.periodStart)} – ${formatDate(review.periodEnd)}`, review.reviewerName, review.rating ?? '—', review.summary] }))} /></Panel>
    <Panel title="Training, certifications, and skills"><ActionForm className="panel-form" button="Add development item" onSuccess={refresh}
      onSave={(body) => api(`/people/${employee.id}/development`, { method: 'POST', body: { ...body, completedOn: body.completedOn || null, expiresOn: body.expiresOn || null } })}>
      <div className="form-grid"><Field label="Type"><select name="itemType"><option value="TRAINING">Training</option><option value="CERTIFICATION">Certification</option><option value="SKILL">Skill</option></select></Field>
        <Field label="Title" name="title" maxLength={160} /><Field label="Provider" name="provider" maxLength={160} required={false} /><Field label="Completed" name="completedOn" type="date" required={false} /><Field label="Expires" name="expiresOn" type="date" required={false} /></div>
      <Field label="Notes" name="notes" maxLength={1000} required={false} />
    </ActionForm><Table headings={['Type','Item','Provider','Completed','Expires']} empty="No development items." rows={data.development.map((item) => ({ id: item.id, cells: [item.itemType.toLowerCase(),item.title,item.provider || '—',item.completedOn ? formatDate(item.completedOn) : '—',item.expiresOn ? formatDate(item.expiresOn) : '—'] }))} /></Panel>
    <Panel title="Employment history"><Table headings={['Date','Change','Previous','New','Notes']} empty="No employment history." rows={data.history.map((item) => ({ id: item.id, cells: [formatDate(item.effectiveOn),item.eventType.replace('_',' '),item.previousValue || '—',item.newValue || '—',item.notes || '—'] }))} /></Panel>
    <Panel title="Leaves of absence"><Table headings={['Start','Planned return','Actual return','Reason']} empty="No leaves of absence recorded."
      rows={data.absences.map((item) => ({ id: item.id, cells: [formatDate(item.startOn),formatDate(item.plannedEndOn),item.actualEndOn ? formatDate(item.actualEndOn) : 'In progress',item.reason] }))} /></Panel>
  </>
}

function People({ list, refresh }) {
  const [role, setRole] = useState('MANAGER')
  const [employeeId, setEmployeeId] = useState(null)
  const [offboardingId, setOffboardingId] = useState(null)
  const [workingId, setWorkingId] = useState(null)
  const [actionError, setActionError] = useState('')
  const [recordId, setRecordId] = useState(null)
  const managers = list.filter((person) => person.role === 'MANAGER' && person.employmentStatus === 'ACTIVE')
  const employee = list.find((person) => person.id === employeeId)
  const offboardingEmployee = list.find((person) => person.id === offboardingId)
  const selectedRecord = list.find((person) => person.id === recordId)
  const selectedRole = managers.length ? role : 'MANAGER'
  async function activate(person) {
    setWorkingId(person.id)
    setActionError('')
    try {
      await api(`/people/${person.id}/lifecycle`, { method: 'PATCH', body: { status: 'ACTIVE', effectiveDate: localToday() } })
      refresh()
    } catch (failure) {
      setActionError(failure.message)
    } finally {
      setWorkingId(null)
    }
  }
  if (selectedRecord) return <EmployeeRecord employee={selectedRecord} managers={managers} close={() => setRecordId(null)} refreshPeople={refresh} />
  return <>
    <Panel title="Add a team member" description="New employees enter onboarding. Share the initial password privately; employees can change it from Account.">
      <ActionForm className="panel-form" button="Create account" onSuccess={() => { setRole('MANAGER'); refresh() }}
        onSave={(body) => api('/people', { method: 'POST', body })}>
        <div className="form-grid">
          <Field label="Full name" name="name" maxLength={120} /><Field label="Work email" name="email" type="email" maxLength={254} />
          <Field label="Role"><select name="role" value={selectedRole} onChange={(event) => setRole(event.target.value)}>
            <option value="MANAGER">Manager</option><option value="EMPLOYEE" disabled={!managers.length}>Employee</option>
          </select></Field>
          {selectedRole === 'EMPLOYEE' && <Field label="Reporting manager"><select name="managerId" defaultValue="" required>
            <option value="" disabled>Choose a manager</option>{managers.map((person) => <option value={person.id} key={person.id}>{person.name} ({person.email})</option>)}
          </select></Field>}
          {selectedRole === 'EMPLOYEE' && <>
            <Field label="Planned start date" name="startDate" type="date" defaultValue={localToday()} />
            <Field label="Job title" name="jobTitle" maxLength={120} placeholder="e.g. Payroll specialist" />
            <Field label="Department" name="department" maxLength={120} placeholder="e.g. Finance" />
          </>}
          <PasswordField label="Initial password" />
        </div>
        {!managers.length && <p className="muted">Create a manager first so employees have an approver.</p>}
      </ActionForm>
    </Panel>
    {employee && <Panel title={`Edit ${employee.name}`} description="Profile and reporting changes apply to future work. Existing leave requests keep their assigned reviewer.">
      <ActionForm key={employee.id} className="panel-form" button="Save employee"
        onSuccess={() => { setEmployeeId(null); refresh() }}
        onSave={(body) => api(`/people/${employee.id}`, { method: 'PATCH', body: { ...body, startDate: body.startDate || null } })}>
        <div className="form-grid">
          <Field label="Full name" name="name" maxLength={120} defaultValue={employee.name} autoFocus />
          <Field label="Work email" name="email" type="email" maxLength={254} defaultValue={employee.email} />
          <Field label="Job title" name="jobTitle" maxLength={120} defaultValue={employee.jobTitle || ''} required={employee.employmentStatus === 'ONBOARDING'} />
          <Field label="Department" name="department" maxLength={120} defaultValue={employee.department || ''} required={employee.employmentStatus === 'ONBOARDING'} />
          <Field label="Start date" name="startDate" type="date" defaultValue={employee.startDate || ''} required={employee.employmentStatus === 'ONBOARDING'} />
        </div>
        <Field label="Reporting manager"><select name="managerId" defaultValue={employee.managerId} required>
          {managers.map((person) => <option value={person.id} key={person.id}>{person.name} ({person.email})</option>)}
        </select></Field>
        <button type="button" className="text-button" onClick={() => setEmployeeId(null)}>Cancel</button>
      </ActionForm>
    </Panel>}
    {offboardingEmployee && <Panel title={`Offboard ${offboardingEmployee.name}`} description="This disables sign-in and preserves the employee’s leave and audit history.">
      <ActionForm key={offboardingEmployee.id} className="panel-form" button="Confirm offboarding"
        onSuccess={() => { setOffboardingId(null); refresh() }}
        onSave={(body) => api(`/people/${offboardingEmployee.id}/lifecycle`, { method: 'PATCH', body: { ...body, status: 'OFFBOARDED' } })}>
        <div className="form-grid">
          <Field label="Last working day" name="effectiveDate" type="date" defaultValue={localToday()} min={offboardingEmployee.startDate || undefined} max={localToday()} />
          <Field label="Reason"><textarea name="reason" maxLength={500} required rows={3} placeholder="Record the reason for offboarding" /></Field>
        </div>
        <button type="button" className="text-button" onClick={() => setOffboardingId(null)}>Cancel</button>
      </ActionForm>
    </Panel>}
    <Panel title="Team directory">
      {actionError && <p className="feedback error panel-inset" role="alert">{actionError}</p>}
      <Table headings={['Name', 'Email', 'Role', 'Position', 'Reports to', 'Status', 'Start date', 'Offboarded', 'Action']} empty="No team members."
        rows={list.map((person) => ({ id: person.id, cells: [
          person.name, person.email, roleNames[person.role], person.role === 'EMPLOYEE'
            ? <>{person.jobTitle || '—'}<small className="cell-detail">{person.department || 'No department'}</small></> : '—',
          person.managerName || '—', <span className={`badge employee-${person.employmentStatus.toLowerCase()}`}>{person.employmentStatus.replace('_', ' ')}</span>,
          person.startDate ? formatDate(person.startDate) : '—', person.endDate
            ? <>{formatDate(person.endDate)}<small className="cell-detail">{person.offboardingReason}</small></> : '—',
          person.role !== 'EMPLOYEE' ? '—' : <div className="row-actions">
            <button className="text-button" aria-label={`Edit ${person.name}`} onClick={() => setEmployeeId(person.id)}>Edit</button>
            <button className="text-button" aria-label={`Open HR record for ${person.name}`} onClick={() => setRecordId(person.id)}>HR record</button>
            {person.employmentStatus === 'ONBOARDING' && <button className="text-button" disabled={workingId === person.id || (person.startDate && person.startDate > localToday())}
              aria-label={`Activate ${person.name}`} onClick={() => activate(person)}>{workingId === person.id ? 'Saving…' : 'Activate'}</button>}
            {['ACTIVE','ON_LEAVE'].includes(person.employmentStatus) && <button className="text-button danger" aria-label={`Offboard ${person.name}`}
              onClick={() => setOffboardingId(person.id)}>Offboard</button>}
          </div>,
        ] }))} />
    </Panel>
  </>
}

function LeaveTypes({ list, refresh }) {
  return <>
    <Panel title="Add a leave type" description="Company members can select this type when requesting leave. The pay classification is recorded on each request.">
      <ActionForm className="panel-form" button="Add leave type" onSuccess={refresh}
        onSave={({ name, paid }) => api('/leave-types', { method: 'POST', body: { name, paid: paid === 'true' } })}>
        <div className="form-grid">
          <Field label="Leave type name" name="name" maxLength={80} placeholder="e.g. Study leave" />
          <Field label="Pay classification"><select name="paid" defaultValue="true"><option value="true">Paid</option><option value="false">Unpaid</option></select></Field>
        </div>
      </ActionForm>
    </Panel>
    <Panel title="Available leave types">
      <Table headings={['Leave type', 'Pay classification', 'Source']} empty="No leave types."
        rows={list.map((type) => ({ id: type.id, cells: [type.name, type.paid ? 'Paid' : 'Unpaid', type.builtIn ? 'Built in' : 'Company'] }))} />
    </Panel>
  </>
}

function EmployeeProfilePage({ profile, refresh }) {
  return <>
    <Panel title="Work details">
      <dl className="profile-details"><div><dt>Work email</dt><dd>{profile.workEmail}</dd></div>
        <div><dt>Job title</dt><dd>{profile.jobTitle || '—'}</dd></div>
        <div><dt>Department</dt><dd>{profile.department || '—'}</dd></div>
        <div><dt>Team</dt><dd>{profile.team || '—'}</dd></div>
        <div><dt>Location</dt><dd>{profile.location || '—'}</dd></div>
        <div><dt>Employment type</dt><dd>{profile.employmentType?.replace('_', ' ') || '—'}</dd></div>
        <div><dt>Probation ends</dt><dd>{profile.probationEndDate ? formatDate(profile.probationEndDate) : '—'}</dd></div>
        <div><dt>Salary</dt><dd>{profile.salaryAmount == null ? '—' : `${profile.salaryCurrency || ''} ${profile.salaryAmount} · ${profile.payFrequency || ''}`}</dd></div>
      </dl>
    </Panel>
    <Panel title="Personal and emergency contact details">
      <ActionForm className="panel-form" button="Save contact details" onSuccess={refresh} onSave={(body) => api('/employee-profile', { method: 'PATCH', body })}>
        <div className="form-grid">
          <Field label="Personal email" name="personalEmail" type="email" maxLength={254} defaultValue={profile.personalEmail || ''} required={false} />
          <Field label="Phone" name="phone" type="tel" maxLength={40} defaultValue={profile.phone || ''} required={false} />
          <Field label="Address" name="address" maxLength={500} defaultValue={profile.address || ''} required={false} />
          <Field label="Emergency contact" name="emergencyContactName" maxLength={120} defaultValue={profile.emergencyContactName || ''} required={false} />
          <Field label="Emergency contact phone" name="emergencyContactPhone" type="tel" maxLength={40} defaultValue={profile.emergencyContactPhone || ''} required={false} />
        </div>
      </ActionForm>
    </Panel>
  </>
}

function DocumentUpload({ employeeId, refresh }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const body = new FormData(event.currentTarget)
      if (!body.get('retentionUntil')) body.delete('retentionUntil')
      await api(employeeId ? `/people/${employeeId}/documents` : '/employee-documents', { method: 'POST', body })
      event.currentTarget.reset()
      refresh()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }
  return <form className="panel-form" onSubmit={submit}>
    <fieldset disabled={busy}><div className="form-grid">
      <Field label="Document type"><select name="category" defaultValue="CONTRACT">
        <option value="CONTRACT">Contract</option><option value="TAX_FORM">Tax form</option><option value="POLICY_ACK">Policy acknowledgement</option><option value="PAYSLIP">Payslip</option><option value="OTHER">Other</option>
      </select></Field>
      <Field label="Keep until (optional)" name="retentionUntil" type="date" required={false} />
      <Field label="File"><input name="file" type="file" accept=".pdf,.docx,.jpg,.jpeg,.png,.txt" required /></Field>
    </div><div className="form-actions"><button className="primary">{busy ? 'Uploading…' : 'Upload document'}</button></div></fieldset>
    {error && <p className="feedback error" role="alert">{error}</p>}
  </form>
}

function DocumentsPage({ list, refresh }) {
  return <>
    <Panel title="Add a document" description="Files are limited to 10 MB. Retention dates prevent early deletion."><DocumentUpload refresh={refresh} /></Panel>
    <Panel title="My documents">
      <Table headings={['File', 'Type', 'Uploaded', 'Keep until', 'Download']} empty="No documents have been added."
        rows={list.map((doc) => ({ id: doc.id, cells: [doc.fileName, doc.category.replace('_', ' '), auditTime.format(new Date(doc.uploadedAt)), doc.retentionUntil ? formatDate(doc.retentionUntil) : '—', <a href={`/api/documents/${doc.id}`}>Download</a>] }))} />
    </Panel>
  </>
}

function BalancesPage({ list }) {
  return <Panel title="Leave balances" description="Accrual is calculated from company policy and approved calendar-day requests.">
    <Table headings={['Leave type', 'Accrued', 'Used', 'Adjustments', 'Available']} empty="Your company has not set up leave policies yet."
      rows={list.map((item) => ({ id: item.leaveTypeId, cells: [item.name, Number(item.accrued).toFixed(2), Number(item.used).toFixed(2), Number(item.adjustment).toFixed(2), Number(item.available).toFixed(2)] }))} />
  </Panel>
}

function GrowthPage({ goals, reviews, development, history, refresh }) {
  return <>
    <Panel title="My goals">
      <ActionForm className="panel-form" button="Add goal" onSuccess={refresh} onSave={(body) => api('/employee-goals', { method: 'POST', body })}>
        <div className="form-grid"><Field label="Goal" name="title" maxLength={160} /><Field label="Due date" name="dueDate" type="date" required={false} /></div>
        <Field label="Description" name="description" maxLength={1000} required={false} />
      </ActionForm>
      <Table headings={['Goal', 'Due date', 'Status']} empty="No goals have been recorded."
        rows={goals.map((goal) => ({ id: goal.id, cells: [<>{goal.title}<small className="cell-detail">{goal.description}</small></>, goal.dueDate ? formatDate(goal.dueDate) : '—',
          <select aria-label={`Status for ${goal.title}`} value={goal.status} onChange={async (event) => { await api(`/employee-goals/${goal.id}`, { method: 'PATCH', body: { status: event.target.value } }); refresh() }}>
            <option value="OPEN">Open</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETE">Complete</option>
          </select>] }))} />
    </Panel>
    <Panel title="Training, certifications, and skills">
      <ActionForm className="panel-form" button="Add development item" onSuccess={refresh}
        onSave={(body) => api('/employee-development', { method: 'POST', body })}>
        <div className="form-grid"><Field label="Type"><select name="itemType"><option value="TRAINING">Training</option><option value="CERTIFICATION">Certification</option><option value="SKILL">Skill</option></select></Field>
          <Field label="Title" name="title" maxLength={160} /><Field label="Provider" name="provider" maxLength={160} required={false} />
          <Field label="Completed" name="completedOn" type="date" required={false} /><Field label="Expires" name="expiresOn" type="date" required={false} /></div>
        <Field label="Notes" name="notes" maxLength={1000} required={false} />
      </ActionForm>
      <Table headings={['Type', 'Item', 'Provider', 'Completed', 'Expires']} empty="No development items have been recorded."
        rows={development.map((item) => ({ id: item.id, cells: [item.itemType.toLowerCase(), item.title, item.provider || '—', item.completedOn ? formatDate(item.completedOn) : '—', item.expiresOn ? formatDate(item.expiresOn) : '—'] }))} />
    </Panel>
    <Panel title="Performance reviews"><Table headings={['Period', 'Reviewer', 'Rating', 'Summary']} empty="No performance reviews are available."
      rows={reviews.map((review) => ({ id: review.id, cells: [`${formatDate(review.periodStart)} – ${formatDate(review.periodEnd)}`, review.reviewerName, review.rating ?? '—', review.summary] }))} /></Panel>
    <Panel title="Employment history"><Table headings={['Date', 'Change', 'Previous', 'New', 'Notes']} empty="No employment changes have been recorded."
      rows={history.map((item) => ({ id: item.id, cells: [formatDate(item.effectiveOn), item.eventType.replace('_', ' '), item.previousValue || '—', item.newValue || '—', item.notes || '—'] }))} /></Panel>
  </>
}

function OrganizationPage({ data, refresh, showProfile = true }) {
  const items = [
    ['departments', 'Department', 'Department name'], ['locations', 'Location', 'Location name'], ['teams', 'Team', 'Team name'],
  ]
  return <>
    {showProfile && <CompanyProfileForm profile={data.companyProfile} refresh={refresh} />}
    {items.map(([kind, label, title]) => <Panel key={kind} title={`Add ${label.toLowerCase()}`}>
      <ActionForm className="panel-form" button={`Add ${label.toLowerCase()}`} onSuccess={refresh}
        onSave={(body) => api(`/organization/${kind}`, { method: 'POST', body })}>
        <div className="form-grid"><Field label={title} name="name" maxLength={120} />
          {kind === 'departments' && <Field label="Department manager"><select name="managerId" defaultValue=""><option value="">None</option>{data.people.filter((person) => person.role === 'MANAGER' && person.employmentStatus === 'ACTIVE').map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}</select></Field>}
          {kind === 'locations' && <Field label="Address" name="detail" maxLength={300} required={false} />}
          {kind === 'teams' && <Field label="Department"><select name="detail" defaultValue=""><option value="">None</option>{data.organization.departments.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>}
        </div>
      </ActionForm>
      <Table headings={kind === 'locations' ? [label, 'Address'] : kind === 'teams' ? [label, 'Department'] : [label, 'Manager']} empty={`No ${kind} added.`}
        rows={data.organization[kind].map((item) => ({ id: item.id, cells: kind === 'locations' ? [item.name, item.detail || '—'] : kind === 'teams' ? [item.name, data.organization.departments.find((d) => d.id === item.detail)?.name || '—'] : [item.name, data.people.find((person) => person.id === item.managerId)?.name || '—'] }))} />
    </Panel>)}
  </>
}

function CompanyProfileForm({ profile, refresh }) {
  async function save(values) {
    const { logo, ...company } = values
    await api('/company-profile', { method: 'PUT', body: {
      ...company,
      companySize: company.companySize || null,
      industry: company.industry || null,
      businessAddress: company.businessAddress || null,
      website: company.website || null,
    } })
    if (logo?.size) {
      if (logo.size > 5 * 1024 * 1024) throw new Error('Choose a logo up to 5 MB.')
      const upload = new FormData()
      upload.set('file', logo)
      await api('/company-profile/logo', { method: 'PUT', body: upload })
    }
  }
  async function removeLogo() {
    await api('/company-profile/logo', { method: 'DELETE' })
    refresh()
  }
  return <Panel title="Company profile" description="These details are used across your workspace. Your logo will be ready for future payslips.">
    {profile.hasLogo && <div className="company-logo-preview"><img src="/api/company-profile/logo" alt={`${profile.companyName} logo`} /><button type="button" className="text-button danger" onClick={removeLogo}>Remove logo</button></div>}
    <ActionForm className="panel-form" button="Save company profile" onSuccess={refresh} onSave={save}>
      <div className="form-grid">
        <Field label="Company name" name="companyName" maxLength={120} defaultValue={profile.companyName} autoComplete="organization" />
        <Field label="Country" name="country" maxLength={100} defaultValue={profile.country || ''} placeholder="e.g. India" autoComplete="country-name" />
        <Field label="Time zone" name="timezone" maxLength={80} defaultValue={profile.timezone || Intl.DateTimeFormat().resolvedOptions().timeZone || ''} placeholder="e.g. Asia/Kolkata" />
        <Field label="Industry" name="industry" maxLength={120} defaultValue={profile.industry || ''} required={false} placeholder="e.g. Financial services" />
        <Field label="Company size"><select name="companySize" defaultValue={profile.companySize || ''}><option value="">Choose later</option>{['1-10','11-50','51-200','201-500','501-1000','1000+'].map((size) => <option key={size} value={size}>{size} employees</option>)}</select></Field>
        <Field label="Website" name="website" type="url" maxLength={254} defaultValue={profile.website || ''} required={false} placeholder="https://example.com" autoComplete="url" />
        <Field label="Company logo"><input type="file" name="logo" accept="image/png,image/jpeg,image/webp" /></Field>
      </div>
      <Field label="Business address"><textarea name="businessAddress" maxLength={500} rows={3} defaultValue={profile.businessAddress || ''} /></Field>
      <p className="muted setup-note">PNG, JPG, or WebP · Up to 5 MB · Optional now, editable later</p>
    </ActionForm>
  </Panel>
}

function CompanySetup({ user, onComplete, onSignOut }) {
  const [step, setStep] = useState(0)
  const [profile, setProfile] = useState(null)
  const [organization, setOrganization] = useState(null)
  const [people, setPeople] = useState([])
  const [role, setRole] = useState('MANAGER')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  const managers = people.filter((person) => person.role === 'MANAGER' && person.employmentStatus === 'ACTIVE')

  async function loadSetup() {
    const [company, org, members] = await Promise.all([
      api('/company-profile'), api('/organization'), api('/people'),
    ])
    setProfile(company)
    setOrganization(org)
    setPeople(members)
    setError('')
  }
  useEffect(() => { loadSetup().catch((failure) => setError(failure.message)) }, [])

  async function finish() {
    setSaving(true)
    setError('')
    try {
      await api('/company-setup/complete', { method: 'POST', body: {} })
      onComplete(await api('/me'))
    } catch (failure) {
      setError(failure.message)
    } finally {
      setSaving(false)
    }
  }

  if (error && !profile) return <main className="setup-shell"><Brand /><p className="feedback error" role="alert">{error}</p><button className="secondary" onClick={() => loadSetup().catch((failure) => setError(failure.message))}>Try again</button></main>
  if (!profile || !organization) return <main className="setup-shell"><Brand /><p className="muted" role="status">Preparing your company setup…</p></main>

  const steps = ['Company profile', 'Organization', 'First team members']
  return <main className="setup-shell">
    <header className="setup-header"><Brand /><button className="secondary" onClick={onSignOut}>Sign out</button></header>
    <section className="setup-intro"><span className="eyebrow">WELCOME TO PAYLUME</span><h1>Set up {profile.companyName}</h1>
      <p>Let’s get your company workspace ready. You can change these details later.</p></section>
    <nav className="setup-progress" aria-label="Company setup steps">{steps.map((label, index) => <button type="button" key={label} onClick={() => index <= step && setStep(index)} aria-current={step === index ? 'step' : undefined} disabled={index > step}>
      <span>{index < step ? '✓' : index + 1}</span>{label}
    </button>)}</nav>
    {error && <p className="feedback error" role="alert">{error}</p>}

    {step === 0 && <>
      <div className="setup-step-heading"><span>01 / 03</span><h2>Tell us about your company</h2><p>Country and time zone are needed for dates and local workflows. Other details are optional.</p></div>
      <CompanyProfileForm profile={profile} refresh={() => loadSetup().catch((failure) => setError(failure.message))} />
      <div className="setup-actions"><span className="muted">Save your country and time zone to continue. Legal name, tax ID, and payroll currency can be added when payroll is configured.</span><button className="primary" disabled={!profile.country || !profile.timezone} onClick={() => setStep(1)}>Continue to organization →</button></div>
    </>}

    {step === 1 && <>
      <div className="setup-step-heading"><span>02 / 03</span><h2>Set up your organization</h2><p>Add departments, locations, and teams now, or do it later from Organization.</p></div>
      <OrganizationPage data={{ organization, people }} showProfile={false} refresh={() => loadSetup().catch((failure) => setError(failure.message))} />
      <div className="setup-actions"><button className="secondary" onClick={() => setStep(0)}>← Back</button><button className="primary" onClick={() => setStep(2)}>Continue to team members →</button></div>
    </>}

    {step === 2 && <>
      <div className="setup-step-heading"><span>03 / 03</span><h2>Add your first team members</h2><p>Create managers first. Employees need a reporting manager. You can add more people later from People.</p></div>
      <Panel title="Add a manager or employee" description="Set an initial password for each account and share it privately. Invite-by-email can be added later.">
        <ActionForm className="panel-form" button={role === 'MANAGER' ? 'Add manager' : 'Add employee'} onSuccess={() => { setRole('MANAGER'); loadSetup().catch((failure) => setError(failure.message)) }}
          onSave={(body) => api('/people', { method: 'POST', body: { ...body, startDate: body.startDate || null } })}>
          <div className="form-grid">
            <Field label="Full name" name="name" maxLength={120} />
            <Field label="Work email" name="email" type="email" maxLength={254} />
            <Field label="Account type"><select name="role" value={role} onChange={(event) => setRole(event.target.value)}><option value="MANAGER">Manager</option><option value="EMPLOYEE" disabled={!managers.length}>Employee</option></select></Field>
            {role === 'EMPLOYEE' && <>
              <Field label="Reporting manager"><select name="managerId" defaultValue="" required><option value="" disabled>Choose a manager</option>{managers.map((manager) => <option key={manager.id} value={manager.id}>{manager.name}</option>)}</select></Field>
              <Field label="Planned start date" name="startDate" type="date" defaultValue={localToday()} />
              <Field label="Job title" name="jobTitle" maxLength={120} placeholder="e.g. Payroll specialist" />
              <Field label="Department" name="department" maxLength={120} placeholder="e.g. Finance" />
            </>}
            <PasswordField label="Initial password" />
          </div>
          {!managers.length && <p className="setup-note">Add a manager first. Employees need an assigned approver.</p>}
        </ActionForm>
        <Table headings={['Name','Email','Role','Status']} empty="No additional team members added yet. The Company Owner account is ready."
          rows={people.filter((person) => ['MANAGER','EMPLOYEE'].includes(person.role)).map((person) => ({ id: person.id, cells: [person.name,person.email,roleNames[person.role],person.employmentStatus.replace('_',' ')] }))} />
      </Panel>
      <div className="setup-actions"><button className="secondary" onClick={() => setStep(1)}>← Back</button><button className="primary" disabled={saving} onClick={finish}>{saving ? 'Finishing…' : 'Finish setup'}</button></div>
    </>}
  </main>
}

function LeavePoliciesPage({ policies, types, refresh }) {
  return <>
    <Panel title="Set a leave policy" description="Accrual and balance figures use calendar days and the current policy year.">
      <ActionForm className="panel-form" button="Save policy" onSuccess={refresh}
        onSave={(body) => api('/leave-policies', { method: 'POST', body: { ...body, annualAllowance: Number(body.annualAllowance), monthlyAccrual: Number(body.monthlyAccrual), carryoverLimit: Number(body.carryoverLimit || 0) } })}>
        <div className="form-grid"><Field label="Leave type"><select name="leaveTypeId">{types.map((type) => <option key={type.id} value={type.id}>{type.name}</option>)}</select></Field>
          <Field label="Annual allowance (days)" name="annualAllowance" type="number" min="0" step="0.5" />
          <Field label="Monthly accrual (days)" name="monthlyAccrual" type="number" min="0" step="0.01" />
          <Field label="Carryover limit (days)" name="carryoverLimit" type="number" min="0" step="0.5" defaultValue="0" />
          <Field label="Effective date" name="effectiveOn" type="date" defaultValue={localToday()} /></div>
      </ActionForm>
    </Panel>
    <Panel title="Company leave policies"><Table headings={['Leave type', 'Paid', 'Annual allowance', 'Monthly accrual', 'Carryover', 'Effective']} empty="No leave policies configured."
      rows={policies.map((policy) => ({ id: policy.id, cells: [policy.name, policy.paid ? 'Yes' : 'No', policy.annualAllowance, policy.monthlyAccrual, policy.carryoverLimit, formatDate(policy.effectiveOn)] }))} /></Panel>
  </>
}

function MyLeave({ user, list, types, refresh, requestedDate }) {
  return <>
    {user.employmentStatus === 'ACTIVE' ? <Panel title="Request leave" description={`Your request will be sent to ${user.managerName}.`}>
      <ActionForm className="panel-form" button="Submit request" onSuccess={refresh}
        onSave={(body) => api('/leave', { method: 'POST', body })}>
        <div className="form-grid three">
          <Field label="Leave type"><select name="type">{types.map((type) => <option key={type.id} value={type.id}>{type.name} · {type.paid ? 'Paid' : 'Unpaid'}</option>)}</select></Field>
          <Field label="Start date" name="start" type="date" defaultValue={requestedDate} />
          <Field label="End date" name="end" type="date" defaultValue={requestedDate} />
        </div>
      </ActionForm>
    </Panel> : <Panel title="Leave requests unavailable" description="Leave requests are available while your employment status is active." />}
    <Panel title="Request history"><LeaveTable list={list} /></Panel>
  </>
}

function Reviews({ list, refresh }) {
  const pending = list.filter((item) => item.status === 'PENDING')
  return <>
    <Panel title="Pending requests">
      {!pending.length && <p className="empty">You’re up to date. No requests need your decision.</p>}
      {pending.map((item) => <div className="review" key={item.id}>
        <div><h3>{item.employeeName}</h3><p>{item.typeName} · {item.paid ? 'Paid' : 'Unpaid'} · {dateRange(item)}</p></div>
        <ActionForm button="Save decision" onSuccess={refresh}
          onSave={(body) => api(`/reviews/${item.id}`, { method: 'PATCH', body })}>
          <div className="form-grid">
            <Field label="Decision"><select name="status" defaultValue="" required>
              <option value="" disabled>Choose a decision</option><option value="APPROVED">Approve</option><option value="REJECTED">Reject</option>
            </select></Field>
            <Field label="Decision note (optional)"><input name="note" maxLength={500} placeholder="Visible to the requester" /></Field>
          </div>
        </ActionForm>
      </div>)}
    </Panel>
    <Panel title="Decision history"><LeaveTable list={list.filter((item) => item.status !== 'PENDING')} reviewing /></Panel>
  </>
}

function Page({ page, user, navigate, onSignOut, requestedDate, onRequest }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const refresh = () => setRevision((value) => value + 1)

  useEffect(() => {
    let active = true
    const overviewRequests = user.role === 'COMPANY_ADMIN'
      ? [['people', '/people'], ['holidays', '/holidays'], ['reviews', '/reviews'], ['audit', '/audit']]
      : user.role === 'MANAGER'
        ? [['holidays', '/holidays'], ['leave', '/leave'], ['reviews', '/reviews'], ['balances', '/employee-balances']]
        : user.role === 'EMPLOYEE'
          ? [['holidays', '/holidays'], ['leave', '/leave'], ['balances', '/employee-balances']]
          : [['companies', '/companies']]
    const requests = page === 'overview' ? overviewRequests
      : page === 'account' ? []
      : page === 'leave' ? [['leave', pagePaths.leave], ['me', pagePaths.me], ['leave-types', pagePaths['leave-types']]]
      : page === 'holidays' && sections[user.role].includes('leave') ? [['holidays', pagePaths.holidays], ['leave', pagePaths.leave]]
      : page === 'organization' ? [['organization', pagePaths.organization], ['people', pagePaths.people], ['companyProfile', '/company-profile']]
      : page === 'leave-policies' ? [['policies', pagePaths['leave-policies']], ['leave-types', pagePaths['leave-types']]]
      : page === 'growth' ? [['goals', pagePaths['employee-goals']], ['reviews', pagePaths['employee-reviews']],
        ['development', pagePaths['employee-development']], ['history', pagePaths['employment-history']]]
      : [[page, pagePaths[page]]]
    Promise.all(requests.map(async ([key, path]) => [key, await api(path)]))
      .then((values) => { if (active) { setData(Object.fromEntries(values)); setError('') } })
      .catch((failure) => {
        if (!active) return
        if (failure.status === 401) onSignOut()
        else setError(failure.message)
      })
    return () => { active = false }
  }, [page, user.role, revision, onSignOut])

  if (error) return <div role="alert" className="panel-inset"><p>{error}</p><button className="secondary" onClick={refresh}>Try again</button></div>
  if (!data) return <p role="status" className="muted">Loading…</p>

  switch (page) {
    case 'overview': return <Overview user={user} data={data} navigate={navigate} onRequest={onRequest} />
    case 'holidays': return <Holidays list={data.holidays} leave={data.leave} editable={user.role === 'COMPANY_ADMIN'}
      canRequest={user.role !== 'COMPANY_ADMIN' && user.employmentStatus === 'ACTIVE'}
      refresh={refresh} onRequest={onRequest} />
    case 'leave-types': return <LeaveTypes list={data['leave-types']} refresh={refresh} />
    case 'people': return <People list={data.people} refresh={refresh} />
    case 'profile': return <EmployeeProfilePage profile={data.profile} refresh={refresh} />
    case 'documents': return <DocumentsPage list={data.documents} refresh={refresh} />
    case 'balances': return <BalancesPage list={data.balances} />
    case 'growth': return <GrowthPage goals={data.goals} reviews={data.reviews} development={data.development} history={data.history} refresh={refresh} />
    case 'organization': return <OrganizationPage data={{ ...data, companyProfile: data.companyProfile }} refresh={refresh} />
    case 'leave-policies': return <LeavePoliciesPage policies={data.policies} types={data['leave-types']} refresh={refresh} />
    case 'leave': return <MyLeave user={data.me} list={data.leave} types={data['leave-types']} refresh={refresh} requestedDate={requestedDate} />
    case 'audit': return <Panel title="Company audit log" description="Showing the latest 100 administrative events.">
      <Table headings={['When', 'Performed by', 'Action', 'Record']} empty="No events have been recorded yet."
        rows={data.audit.map((event) => ({ id: event.id, cells: [
          auditTime.format(new Date(event.createdAt)), event.actorName, auditActions[event.action] || event.action, event.targetLabel,
        ] }))} />
    </Panel>
    case 'reviews': return <Reviews list={data.reviews} refresh={refresh} />
    case 'companies': return <Panel title="Registered companies">
      <Table headings={['Company', 'Registered on', 'Members']} empty="No companies have registered."
        rows={data.companies.map((company) => ({ id: company.id, cells: [company.name, formatDate(company.createdOn), company.peopleCount] }))} />
    </Panel>
    case 'account': return <Panel title="Change password" description="Use at least 12 characters. Sign in again after saving.">
      <ActionForm className="panel-form" button="Change password" onSuccess={onSignOut}
        onSave={(body) => api('/password', { method: 'POST', body })}>
        <div className="form-grid"><PasswordField label="Current password" name="current" existing />
          <PasswordField label="New password" name="replacement" /></div>
      </ActionForm>
    </Panel>
  }
}

function Workspace({ user, onSignOut }) {
  const [page, setPage] = useState('overview')
  const [requestedDate, setRequestedDate] = useState('')
  const [error, setError] = useState('')
  const [signingOut, setSigningOut] = useState(false)
  const employeePortal = ['EMPLOYEE', 'MANAGER'].includes(user.role) ? ['profile', 'documents', 'balances', 'growth'] : []
  const adminTools = user.role === 'COMPANY_ADMIN' ? ['leave-types', 'organization', 'leave-policies'] : []
  const available = ['overview', ...sections[user.role], ...adminTools, ...employeePortal, 'account']
  function navigate(destination) {
    setRequestedDate('')
    setPage(destination)
  }
  function requestOn(date) {
    setRequestedDate(date)
    setPage('leave')
  }
  async function signOut() {
    setError('')
    setSigningOut(true)
    try {
      await api('/logout', { method: 'POST' })
      onSignOut()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setSigningOut(false)
    }
  }
  if (user.role === 'COMPANY_ADMIN' && !user.companySetupComplete) {
    return <CompanySetup user={user} onSignOut={signOut} onComplete={onSignOut} />
  }
  return <div className="workspace">
    <a className="skip-link" href="#main">Skip to content</a>
    <aside className="sidebar">
      <Brand />
      <nav aria-label="Workspace">{available.map((item) => <button key={item} onClick={() => navigate(item)} aria-current={page === item ? 'page' : undefined}>
        <span aria-hidden="true">{routes[item][0]}</span>{routes[item][1]}
      </button>)}</nav>
      <div className="sidebar-footer">
        <span className="avatar" aria-hidden="true">{Array.from(user.name)[0]?.toUpperCase()}</span>
        <div><strong>{user.name}</strong><small>{roleNames[user.role]}</small></div>
      </div>
    </aside>
    <main className="main" id="main" tabIndex="-1">
      <header className="page-header"><div><p className="eyebrow">{user.companyName || 'PLATFORM ADMINISTRATION'}</p>
        <h1>{routes[page][1]}</h1></div><button className="secondary" disabled={signingOut} onClick={signOut}>Sign out</button></header>
      {error && <p className="feedback error" role="alert">{error}</p>}
      <Page key={page} page={page} user={user} navigate={navigate} onSignOut={onSignOut} requestedDate={requestedDate} onRequest={requestOn} />
    </main>
  </div>
}

function App() {
  const [user, setUser] = useState(undefined)
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)
  const onSignOut = useCallback(() => setUser(null), [])
  useEffect(() => {
    let active = true
    api('/me').then((person) => { if (active) setUser(person) }).catch((failure) => {
      if (!active) return
      if (failure.status === 401) setUser(null)
      else setError('Could not connect to PayLume. Check that the server is running and try again.')
    })
    return () => { active = false }
  }, [attempt])

  if (user === undefined) return <main className="startup">
    <Brand />
    {error ? <><p role="alert">{error}</p><button className="secondary" onClick={() => { setError(''); setAttempt(attempt + 1) }}>Try again</button></>
      : <p role="status">Loading your workspace…</p>}
  </main>
  return user ? <Workspace user={user} onSignOut={onSignOut} /> : <Auth onLogin={setUser} />
}

createRoot(document.getElementById('root')).render(<App />)
