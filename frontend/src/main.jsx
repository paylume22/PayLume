import { cloneElement, useCallback, useEffect, useId, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api } from './api.js'
import Calendar from './Calendar.jsx'
import './styles.css'

const roleNames = { OWNER: 'Platform owner', COMPANY_ADMIN: 'Company admin', MANAGER: 'Manager', EMPLOYEE: 'Employee' }
const routes = {
  overview: ['◈', 'Overview'],
  holidays: ['▦', 'Calendar'],
  'leave-types': ['◫', 'Leave types'],
  leave: ['◷', 'My leave'],
  reviews: ['✓', 'Approvals'],
  people: ['◎', 'People'],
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
  audit: '/audit', profile: '/me',
  'leave-types': '/leave-types',
}

function Overview({ user, data, navigate, onRequest }) {
  const today = localToday()
  const options = {
    companies: ['Registered companies', data.companies?.length],
    holidays: ['Upcoming holidays', data.holidays?.filter((day) => day.date >= today).length],
    leave: ['My pending requests', data.leave?.filter((item) => item.status === 'PENDING').length],
    reviews: ['Awaiting my decision', data.reviews?.filter((item) => item.status === 'PENDING').length],
    people: ['Company members', data.people?.length],
    audit: ['Recent audit events', data.audit?.length],
  }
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
    {data.holidays && <Calendar holidays={data.holidays} leave={data.leave} today={today}
      canRequest={Boolean(data.leave) && (user.role !== 'EMPLOYEE' || user.employmentStatus === 'ACTIVE')} onRequest={onRequest} />}
  </>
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

function People({ list, refresh }) {
  const [role, setRole] = useState('MANAGER')
  const [employeeId, setEmployeeId] = useState(null)
  const [offboardingId, setOffboardingId] = useState(null)
  const [workingId, setWorkingId] = useState(null)
  const [actionError, setActionError] = useState('')
  const managers = list.filter((person) => person.role === 'MANAGER')
  const employee = list.find((person) => person.id === employeeId)
  const offboardingEmployee = list.find((person) => person.id === offboardingId)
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
            {person.employmentStatus === 'ONBOARDING' && <button className="text-button" disabled={workingId === person.id || (person.startDate && person.startDate > localToday())}
              aria-label={`Activate ${person.name}`} onClick={() => activate(person)}>{workingId === person.id ? 'Saving…' : 'Activate'}</button>}
            {person.employmentStatus === 'ACTIVE' && <button className="text-button danger" aria-label={`Offboard ${person.name}`}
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
    </Panel> : <Panel title="Leave requests unavailable" description="You can submit leave requests after your onboarding is complete and your employment is active." />}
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
    const keys = page === 'overview' ? sections[user.role] : page === 'account' ? []
      : page === 'leave' ? ['leave', 'profile', 'leave-types']
      : page === 'holidays' && sections[user.role].includes('leave') ? ['holidays', 'leave'] : [page]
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
    case 'overview': return <Overview user={user} data={data} navigate={navigate} onRequest={onRequest} />
    case 'holidays': return <Holidays list={data.holidays} leave={data.leave} editable={user.role === 'COMPANY_ADMIN'}
      canRequest={user.role !== 'COMPANY_ADMIN' && (user.role !== 'EMPLOYEE' || user.employmentStatus === 'ACTIVE')}
      refresh={refresh} onRequest={onRequest} />
    case 'leave-types': return <LeaveTypes list={data['leave-types']} refresh={refresh} />
    case 'people': return <People list={data.people} refresh={refresh} />
    case 'leave': return <MyLeave user={data.profile} list={data.leave} types={data['leave-types']} refresh={refresh} requestedDate={requestedDate} />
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
  const available = ['overview', ...sections[user.role], ...(user.role === 'COMPANY_ADMIN' ? ['leave-types'] : []), 'account']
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
