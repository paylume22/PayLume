import { cloneElement, useCallback, useEffect, useId, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api } from './api.js'
import './styles.css'

const roleNames = { OWNER: 'Platform owner', COMPANY_ADMIN: 'Company admin', MANAGER: 'Manager', EMPLOYEE: 'Employee' }
const leaveTypes = { ANNUAL: 'Annual leave', SICK: 'Sick leave', PERSONAL: 'Personal leave', OTHER: 'Other leave' }
const routes = {
  overview: ['◈', 'Overview'],
  holidays: ['▦', 'Holidays'],
  leave: ['◷', 'My leave'],
  reviews: ['✓', 'Approvals'],
  people: ['◎', 'People'],
  companies: ['▤', 'Companies'],
  account: ['⚙', 'Account'],
}
const sections = {
  OWNER: ['companies'],
  COMPANY_ADMIN: ['holidays', 'reviews', 'people'],
  MANAGER: ['holidays', 'leave', 'reviews'],
  EMPLOYEE: ['holidays', 'leave'],
}
const dateFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeZone: 'UTC' })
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

function ActionForm({ children, onSave, button, className = '', onSuccess }) {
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
    {saved && <p className="feedback success" role="status">Saved.</p>}
  </form>
}

function Auth({ onLogin }) {
  const [register, setRegister] = useState(false)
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
        <h2>{register ? 'Register your company' : 'Sign in'}</h2>
        <p className="muted">{register ? 'Create your company workspace and its first administrator.' : 'Use your work email to access your workspace.'}</p>
        <ActionForm key={String(register)} button={register ? 'Create workspace' : 'Sign in'} onSave={async (values) => {
          if (register) await api('/register', { method: 'POST', body: values })
          const body = new URLSearchParams({ email: values.email.trim(), password: values.password })
          await api('/login', { method: 'POST', body })
          onLogin(await api('/me'))
        }}>
          {register && <><Field label="Company name" name="company" maxLength={120} autoComplete="organization" />
            <Field label="Your name" name="name" maxLength={120} autoComplete="name" /></>}
          <Field label="Work email" name="email" type="email" maxLength={254} autoComplete="username" />
          <PasswordField existing={!register} />
          {register && <small className="muted">Use at least 12 characters.</small>}
        </ActionForm>
        <button className="text-button auth-toggle" onClick={() => setRegister(!register)}>
          {register ? 'Back to sign in' : 'Register a company'}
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
      reviewing ? item.employeeName : item.reviewerName, leaveTypes[item.type], dateRange(item),
      <span className={`badge ${item.status.toLowerCase()}`}>{statusLabel(item.status)}</span>,
      item.reviewNote || '—',
    ] }))} />
}

function dateRange(item) {
  return item.start === item.end ? formatDate(item.start) : `${formatDate(item.start)} – ${formatDate(item.end)}`
}

const pagePaths = {
  holidays: '/holidays', leave: '/leave', reviews: '/reviews', people: '/people', companies: '/companies',
}

function Overview({ user, data, navigate }) {
  const today = localToday()
  const options = {
    companies: ['Registered companies', data.companies?.length],
    holidays: ['Upcoming holidays', data.holidays?.filter((day) => day.date >= today).length],
    leave: ['My pending requests', data.leave?.filter((item) => item.status === 'PENDING').length],
    reviews: ['Awaiting my decision', data.reviews?.filter((item) => item.status === 'PENDING').length],
    people: ['Company members', data.people?.length],
  }
  const upcoming = data.holidays?.filter((day) => day.date >= today).slice(0, 4)
  return <>
    <div className="overview-banner">
      <span className="eyebrow">{user.companyName || 'PAYLUME PLATFORM'}</span>
      <h2>Welcome, {user.name}.</h2>
      <p>{user.role === 'OWNER' ? 'View the companies using PayLume HR.' : 'See what needs your attention and plan your time off.'}</p>
    </div>
    <div className="metrics">{sections[user.role].map((section) => <button className="metric" key={section} onClick={() => navigate(section)}>
      <span className="metric-icon" aria-hidden="true">{routes[section][0]}</span>
      <span className="metric-value">{options[section][1]}</span><span>{options[section][0]}</span>
    </button>)}</div>
    {upcoming && <Panel title="Next company holidays">
      <Table headings={['Holiday', 'Date']} empty="No upcoming holidays have been published."
        rows={upcoming.map((day) => ({ id: day.id, cells: [day.name, formatDate(day.date)] }))} />
    </Panel>}
  </>
}

function Holidays({ list, editable, refresh }) {
  const currentYear = localToday().slice(0, 4)
  const [year, setYear] = useState(currentYear)
  const [error, setError] = useState('')
  const [changing, setChanging] = useState(false)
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
    {editable && <Panel title="Publish a holiday">
      <ActionForm className="panel-form" button="Add holiday" onSave={(body) => api('/holidays', { method: 'POST', body })}
        onSuccess={refresh}>
        <div className="form-grid"><Field label="Holiday name" name="name" maxLength={120} /><Field label="Date" name="date" type="date" /></div>
      </ActionForm>
    </Panel>}
    <Panel title="Company holiday calendar">
      <div className="filter"><Field label="Year"><select value={selected} onChange={(event) => setYear(event.target.value)}>
        {years.map((option) => <option key={option}>{option}</option>)}
      </select></Field></div>
      {error && <p className="feedback error panel-inset" role="alert">{error}</p>}
      <Table headings={editable ? ['Holiday', 'Date', 'Action'] : ['Holiday', 'Date']} empty={`No holidays published for ${selected}.`}
        rows={list.filter((day) => day.date.startsWith(selected)).map((day) => ({ id: day.id, cells: editable
          ? [day.name, formatDate(day.date), <button className="text-button danger" disabled={changing} onClick={() => remove(day)}>Remove</button>]
          : [day.name, formatDate(day.date)] }))} />
    </Panel>
  </>
}

function People({ list, refresh }) {
  const [role, setRole] = useState('MANAGER')
  const managers = list.filter((person) => person.role === 'MANAGER')
  const selectedRole = managers.length ? role : 'MANAGER'
  return <>
    <Panel title="Add a team member" description="Share the initial password privately. Team members can change it from Account.">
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
          <PasswordField label="Initial password" />
        </div>
        {!managers.length && <p className="muted">Create a manager first so employees have an approver.</p>}
      </ActionForm>
    </Panel>
    <Panel title="Team directory">
      <Table headings={['Name', 'Email', 'Role', 'Reports to']} empty="No team members."
        rows={list.map((person) => ({ id: person.id, cells: [person.name, person.email, roleNames[person.role], person.managerName || '—'] }))} />
    </Panel>
  </>
}

function MyLeave({ user, list, refresh }) {
  return <>
    <Panel title="Request leave" description={`Your request will be sent to ${user.managerName}.`}>
      <ActionForm className="panel-form" button="Submit request" onSuccess={refresh}
        onSave={(body) => api('/leave', { method: 'POST', body })}>
        <div className="form-grid three">
          <Field label="Leave type"><select name="type">{Object.entries(leaveTypes).map(([value, name]) => <option key={value} value={value}>{name}</option>)}</select></Field>
          <Field label="Start date" name="start" type="date" /><Field label="End date" name="end" type="date" />
        </div>
      </ActionForm>
    </Panel>
    <Panel title="Request history"><LeaveTable list={list} /></Panel>
  </>
}

function Reviews({ list, refresh }) {
  const pending = list.filter((item) => item.status === 'PENDING')
  return <>
    <Panel title="Pending requests">
      {!pending.length && <p className="empty">You’re up to date. No requests need your decision.</p>}
      {pending.map((item) => <div className="review" key={item.id}>
        <div><h3>{item.employeeName}</h3><p>{leaveTypes[item.type]} · {dateRange(item)}</p></div>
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

function Page({ page, user, navigate, onSignOut }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const refresh = () => setRevision((value) => value + 1)

  useEffect(() => {
    let active = true
    const keys = page === 'overview' ? sections[user.role] : page === 'account' ? [] : [page]
    Promise.all(keys.map(async (key) => [key, await api(pagePaths[key])]))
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
    case 'overview': return <Overview user={user} data={data} navigate={navigate} />
    case 'holidays': return <Holidays list={data.holidays} editable={user.role === 'COMPANY_ADMIN'} refresh={refresh} />
    case 'people': return <People list={data.people} refresh={refresh} />
    case 'leave': return <MyLeave user={user} list={data.leave} refresh={refresh} />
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
  const [error, setError] = useState('')
  const [signingOut, setSigningOut] = useState(false)
  const available = ['overview', ...sections[user.role], 'account']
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
  return <div className="workspace">
    <a className="skip-link" href="#main">Skip to content</a>
    <aside className="sidebar">
      <Brand />
      <nav aria-label="Workspace">{available.map((item) => <button key={item} onClick={() => setPage(item)} aria-current={page === item ? 'page' : undefined}>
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
      <Page key={page} page={page} user={user} navigate={setPage} onSignOut={onSignOut} />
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
