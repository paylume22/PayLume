import { Component, useCallback, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api } from './api.js'
import Calendar from './Calendar.jsx'
import RecruitmentPage from './RecruitmentPage.jsx'
import { PayrollInbox, PayslipDownload, PayslipSummary } from './PayslipExtras.jsx'
import { ActionForm, Field, OfferLetterDownload, Panel, SetupLinkCard, Table, formValues } from './components.jsx'
import './styles.css'

const roleNames = { OWNER: 'Platform owner', COMPANY_ADMIN: 'Company Owner', MANAGER: 'Manager', EMPLOYEE: 'Employee' }
const workspaceNames = { PLATFORM: 'Platform', COMPANY: 'Company Owner', MANAGER: 'Manager', EMPLOYEE: 'Employee' }
const roleAccess = {
  MANAGER: 'Can add employees to their own team, see their direct reports, review assigned leave requests, and use manager self-service. Company settings and company-wide employee administration stay with the Company Owner.',
  EMPLOYEE: 'Can use personal self-service: update their profile, request leave, view their balances and documents, and access their own growth and employment records.',
}
const routes = {
  overview: ['◈', 'Overview'],
  holidays: ['▦', 'Calendar'],
  'leave-types': ['◫', 'Leave types'],
  leave: ['◷', 'My leave'],
  reviews: ['✓', 'Approvals'],
  people: ['◎', 'People'],
  recruitment: ['◈', 'Recruitment'],
  organization: ['▥', 'Organization'],
  'leave-policies': ['◧', 'Leave policies'],
  profile: ['◉', 'My profile'],
  documents: ['▧', 'My documents'],
  balances: ['◫', 'Leave balances'],
  growth: ['✦', 'Growth & reviews'],
  audit: ['≡', 'Audit log'],
  security: ['⌑', 'Access & sessions'],
  onboarding: ['☑', 'Onboarding templates'],
  companies: ['▤', 'Companies'],
  account: ['⚙', 'Account'],
  attendance: ['◷', 'Attendance'],
  payroll: ['₹', 'Payroll'],
  payslips: ['▤', 'My payslips'],
}
const sections = {
  OWNER: ['companies'],
  COMPANY_ADMIN: ['holidays', 'reviews', 'recruitment', 'people', 'onboarding', 'audit', 'security', 'attendance', 'payroll', 'payslips'],
  MANAGER: ['holidays', 'reviews', 'people', 'attendance'],
}
const personalSections = ['profile', 'documents', 'balances', 'growth']
const navigationGroups = [
  { label: 'Workspace', items: ['overview', 'companies', 'holidays'] },
  { label: 'People', items: ['people', 'recruitment', 'onboarding', 'profile', 'documents', 'growth'] },
  { label: 'Time and pay', items: ['reviews', 'leave', 'balances', 'attendance', 'payroll', 'payslips'] },
  { label: 'Settings', items: ['organization', 'leave-types', 'leave-policies', 'audit', 'security', 'account'] },
]
const documentLabels = {
  OFFER_LETTER: 'Offer letter', OFFER_ACCEPTANCE: 'Signed offer acceptance', CONTRACT: 'Contract', TAX_FORM: 'Tax form',
  POLICY_ACK: 'Policy acknowledgement', PAYSLIP: 'Payslip', OTHER: 'Other',
}
const dateFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeZone: 'UTC' })
const auditTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })
const auditActions = {
  COMPANY_REGISTERED: 'Company registered',
  COMPANY_PROFILE_UPDATED: 'Company profile updated',
  PAYROLL_COMPANY_DETAILS_UPDATED: 'Company payroll details updated',
  BANK_DETAILS_CHANGE_REQUESTED: 'Employee payroll detail change requested',
  BANK_DETAILS_UPDATED: 'Payroll details updated',
  BANK_DETAILS_CHANGE_APPROVED: 'Payroll detail change approved',
  BANK_DETAILS_CHANGE_REJECTED: 'Payroll detail change rejected',
  BANK_DETAILS_REVEALED: 'Payroll details explicitly revealed',
  BANK_TRANSFER_EXPORTED: 'Bank transfer file exported',
  COMPANY_LOGO_UPLOADED: 'Company logo uploaded',
  COMPANY_LOGO_REMOVED: 'Company logo removed',
  ACCOUNT_CREATED: 'Account created',
  ACCOUNT_ROLE_CHANGED: 'Account role changed',
  ORGANIZATION_STRUCTURE_CHANGED: 'Organization structure changed',
  OFFER_LETTER_GENERATED: 'Offer letter generated',
  OFFER_ACCEPTED: 'Offer acceptance recorded',
  ONBOARDING_TEMPLATE_UPDATED: 'Onboarding template updated',
  EMPLOYEE_ONBOARDING_STARTED: 'Employee onboarding started',
  CANDIDATE_ADDED: 'Candidate added',
  CANDIDATE_STAGE_CHANGED: 'Candidate stage changed',
  CANDIDATE_INTERVIEW_SCHEDULED: 'Candidate interview scheduled',
  CANDIDATE_HIRED: 'Candidate entered employee onboarding',
  EMPLOYEE_UPDATED: 'Employee updated',
  EMPLOYEE_ACTIVATED: 'Employee activated',
  EMPLOYEE_OFFBOARDED: 'Employee offboarded',
  MANAGER_CHANGED: 'Reporting manager changed',
  HOLIDAY_ADDED: 'Holiday published',
  HOLIDAY_UPDATED: 'Holiday edited',
  HOLIDAY_REMOVED: 'Holiday removed',
  LEAVE_TYPE_ADDED: 'Leave type added',
  WEEKLY_OFF_DAYS_UPDATED: 'Weekly off days updated',
  PAY_COMPONENT_WAGE_FLAG_CHANGED: 'Pay component wage classification changed',
  PAYROLL_RULE_CREATED: 'Payroll rule created',
  PAYROLL_RULE_UPDATED: 'Payroll rule updated',
  PAYROLL_RULE_DISABLED: 'Payroll rule disabled',
  PAYROLL_RULE_ASSIGNED: 'Payroll rule assignment changed',
  PAYROLL_RULE_LINE_ADJUSTED: 'Payroll rule line adjusted',
  PAYROLL_ADJUSTMENT_ADDED: 'Payroll correction line added',
  PAYROLL_ADJUSTMENT_REMOVED: 'Payroll correction line removed',
  PAYROLL_RUN_REOPENED: 'Paid payroll run reopened for correction',
  SALARY_REVISION_CREATED: 'Salary revision recorded',
  ATTENDANCE_WARNING_ACKNOWLEDGED: 'Payroll created with unconfirmed attendance',
  ATTENDANCE_MONTH_REOPENED: 'Attendance month reopened',
}
const formatDate = (value) => dateFormat.format(new Date(`${value}T00:00:00Z`))
const statusLabel = (value) => ({ CANCELLED: 'Cancelled' }[value] || value[0] + value.slice(1).toLowerCase())
const attendanceLabel = (value) => ({
  ON_PAID_LEAVE: 'On paid leave', ON_UNPAID_LEAVE: 'On unpaid leave', HALF_DAY: 'Half day',
  WEEKLY_OFF: 'Weekly off', PRESENT: 'Present', ABSENT: 'Absent', HOLIDAY: 'Holiday',
  SELF: 'Self', MANAGER: 'Manager', OWNER: 'Owner', LEAVE_APPROVAL: 'Leave approval', NEW: 'New record', REMOVED: 'Removed (leave cancelled)',
}[value] || statusLabel(value))
function parseCsv(text) {
  const rows = []
  let row = [], value = '', quoted = false
  for (let i = 0; i < text.length; i += 1) {
    const char = text[i]
    if (quoted && char === '"' && text[i + 1] === '"') { value += '"'; i += 1 }
    else if (char === '"') quoted = !quoted
    else if (char === ',' && !quoted) { row.push(value); value = '' }
    else if ((char === '\n' || char === '\r') && !quoted) {
      if (char === '\r' && text[i + 1] === '\n') i += 1
      row.push(value); if (row.some((cell) => cell.trim())) rows.push(row)
      row = []; value = ''
    } else value += char
  }
  row.push(value); if (row.some((cell) => cell.trim())) rows.push(row)
  return rows
}
const localToday = () => {
  const now = new Date()
  return [now.getFullYear(), now.getMonth() + 1, now.getDate()].map((value) => String(value).padStart(2, '0')).join('-')
}

function Brand() {
  return <div className="brand"><img className="brand-mark" src="/workharbor-mark.png" alt="" width="37" height="37" /><span>WorkHarbor</span></div>
}

function PasswordField({ label = 'Password', name = 'password', existing = false }) {
  return <Field label={label} name={name} type="password" minLength={existing ? undefined : 12} maxLength={72}
    autoComplete={existing ? 'current-password' : 'new-password'} />
}

function Auth({ onLogin }) {
  const [mode, setMode] = useState(() => {
    const params = new URLSearchParams(window.location.search)
    return params.has('reset') ? 'reset' : 'login'
  })
  const [notice, setNotice] = useState('')
  const register = mode === 'register'
  const resetToken = new URLSearchParams(window.location.search).get('reset') || ''
  const title = register ? 'Register your company' : mode === 'reset' ? 'Set your password' : 'Sign in'
  const description = register ? 'Create your company workspace and become its Company Owner.'
    : mode === 'reset' ? 'Choose a password using the one-time setup link shared with you.' : 'Use your work email to access your workspace.'

  function backToLogin() {
    setMode('login')
    setNotice('')
    if (window.location.search) window.history.replaceState({}, '', window.location.pathname)
  }

  return <main className="auth">
    <section className="auth-brand">
      <Brand />
      <div className="auth-title"><span className="eyebrow">PEOPLE OPERATIONS PLATFORM</span>
        <h1>People operations, made simple.</h1>
        <p>Manage your team, time off, and employee lifecycle in one clear workspace.</p>
        <ul className="auth-highlights" aria-label="WorkHarbor workspace features">
          <li><span aria-hidden="true">✓</span> Employee records</li>
          <li><span aria-hidden="true">✓</span> Leave management</li>
          <li><span aria-hidden="true">✓</span> Onboarding workflows</li>
        </ul>
      </div>
      <div className="auth-art" aria-hidden="true" />
    </section>
    <section className="auth-form">
      <div className="auth-card">
        <span className="auth-card-eyebrow">{register ? 'COMPANY SETUP' : mode === 'reset' ? 'TEAM ACCOUNT SETUP' : 'YOUR WORKSPACE'}</span>
          <h2>{title}</h2>
          <p className="muted">{description}</p>
          {notice && <p className="feedback success" role="status">{notice}</p>}
          <ActionForm key={mode} button={register ? 'Create workspace' : mode === 'reset' ? 'Set password' : 'Sign in'}
            successMessage="Saved."
            onSuccess={mode === 'reset' ? () => { backToLogin(); setNotice('Your password was set. Sign in with your new password.') } : undefined}
            onSave={async (values) => {
              if (mode === 'reset') {
                await api('/password/reset', { method: 'POST', body: { token: resetToken, replacement: values.replacement } })
                return
              }
              if (register) {
                const matches = await api('/registration/check', { method: 'POST', body: { company: values.company, email: values.email.trim() } })
                if (matches.duplicateName) throw new Error('A workspace with this company name already exists. Ask its Company Owner to invite you, or sign in.')
                await api('/register', { method: 'POST', body: {
                  ...values,
                  termsAccepted: values.termsAccepted === 'on',
                  privacyAccepted: values.privacyAccepted === 'on',
                } })
                try {
                  const body = new URLSearchParams({ email: values.email.trim(), password: values.password })
                  await api('/login', { method: 'POST', body })
                  onLogin(await api('/me'))
                } catch {
                  setMode('login')
                  setNotice('Your workspace is ready. Sign in with the email and password you just registered.')
                }
                return
              }
              const body = new URLSearchParams({ email: values.email.trim(), password: values.password })
              await api('/login', { method: 'POST', body })
              onLogin(await api('/me'))
            }}>
            {register && <><Field label="Company name" name="company" maxLength={120} autoComplete="organization" />
              <Field label="Your name" name="name" maxLength={120} autoComplete="name" /></>}
            {(mode !== 'reset') && <Field label="Work email" name="email" type="email" maxLength={254} autoComplete="username" />}
            {mode === 'reset' && <input type="hidden" name="token" value={resetToken} />}
            <PasswordField label={mode === 'reset' ? 'New password' : 'Password'} name={mode === 'reset' ? 'replacement' : 'password'} existing={!register && mode !== 'reset'} />
            {(register || mode === 'reset') && <small className="muted">Use at least 12 characters.</small>}
            {register && <>
              <PasswordField label="Confirm password" name="passwordConfirmation" />
              <div className="consent-list">
                <label><input type="checkbox" name="termsAccepted" required /><span>I agree to the <a href="/terms.html" target="_blank" rel="noreferrer">draft Terms of Service</a>.</span></label>
                <label><input type="checkbox" name="privacyAccepted" required /><span>I have read the <a href="/privacy.html" target="_blank" rel="noreferrer">draft Privacy Policy</a>.</span></label>
              </div>
            </>}
          </ActionForm>
          <div className="auth-links">
            <div className={mode === 'login' ? 'auth-register-link' : 'auth-back-link'}>
              {mode === 'login' && <span>New to WorkHarbor?</span>}
              <button className="text-button" onClick={() => {
                if (mode === 'reset') backToLogin()
                else { setMode(register ? 'login' : 'register'); setNotice('') }
              }}>
                {mode === 'register' || mode === 'reset' ? 'Back to sign in' : 'Register a company'}
              </button>
            </div>
          </div>
      </div>
    </section>
  </main>
}

function LeaveTable({ list, reviewing = false, onCancel }) {
  return <Table headings={[reviewing ? 'Employee' : 'Reviewer', 'Leave type', 'Dates', 'Status', 'Decision note', ...(onCancel ? ['Action'] : [])]}
    empty={reviewing ? 'No completed decisions.' : 'You haven’t submitted a leave request yet.'}
    rows={list.map((item) => ({ id: item.id, cells: [
      reviewing ? item.employeeName : item.reviewerName, <>{item.typeName}<small className="cell-detail">{item.paid ? 'Paid' : 'Unpaid'}</small>{item.insufficientBalance && <small className="cell-detail">Manager review needed: exceeds available balance</small>}</>, dateRange(item),
      <span className={`badge ${item.status.toLowerCase()}`}>{statusLabel(item.status)}</span>,
      item.reviewNote || '—',
      ...(onCancel ? [(['PENDING', 'APPROVED'].includes(item.status)
        ? <button className="text-button danger" onClick={() => onCancel(item.id)}>Cancel request</button>
        : '—')] : []),
    ] }))} />
}

function dateRange(item) {
  return item.start === item.end ? formatDate(item.start) : `${formatDate(item.start)} – ${formatDate(item.end)}`
}

const pagePaths = {
  holidays: '/holidays', leave: '/leave', reviews: '/reviews', people: '/people', companies: '/companies', security: '/security/sessions', onboarding: '/onboarding/templates',
  audit: '/audit', me: '/me',
  recruitment: '/recruitment',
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

function MyOnboardingTasks({ tasks = [], refresh }) {
  const [working, setWorking] = useState('')
  const [error, setError] = useState('')
  if (!tasks.length) return null
  async function markDone(task) {
    setWorking(task.id)
    setError('')
    try {
      await api(`/people/${task.employeeId}/tasks/${task.id}`, { method: 'PATCH', body: { completed: true } })
      refresh()
    } catch (failure) { setError(failure.message) }
    finally { setWorking('') }
  }
  return <Panel title="My onboarding tasks" description="Unfinished tasks and required documents assigned to you.">
    {error && <p className="feedback error" role="alert">{error}</p>}
    <div className="dashboard-list">{tasks.map((task) => <div className="dashboard-list-item static" key={task.id}>
      <span className="request-mark pending">{task.taskType === 'DOCUMENT' ? '▧' : '✓'}</span><span><strong>{task.title}</strong><small>{task.taskType === 'DOCUMENT' ? 'Required document' : 'Onboarding task'} · {task.dueDate ? `Due ${formatDate(task.dueDate)}` : 'No due date'}</small></span>
      <button className="text-button" disabled={working === task.id} onClick={() => markDone(task)}>{working === task.id ? 'Saving…' : 'Complete'}</button>
    </div>)}</div>
  </Panel>
}

function Overview({ user, data, navigate, onRequest, refresh, personalView, canRequestLeave }) {
  const today = localToday()
  const now = new Date()
  const hour = now.getHours()
  const greeting = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening'
  const upcomingHolidays = (data.holidays || []).filter((day) => day.date >= today).sort((a, b) => a.date.localeCompare(b.date)).slice(0, 4)
  const pendingLeave = (data.leave || []).filter((item) => item.status === 'PENDING')
  const pendingReviews = (data.reviews || []).filter((item) => item.status === 'PENDING')

  if (user.role === 'COMPANY_ADMIN' && !personalView) {
    const people = data.people || []
    const activeCount = people.filter((person) => person.employmentStatus === 'ACTIVE').length
    const onboardingCount = people.filter((person) => person.employmentStatus === 'ONBOARDING').length
    const leaveCount = people.filter((person) => person.employmentStatus === 'ON_LEAVE').length
    const workforce = [
      ['Active', activeCount, 'active'], ['Onboarding', onboardingCount, 'onboarding'], ['On leave', leaveCount, 'on-leave'],
      ['Offboarded', people.filter((person) => person.employmentStatus === 'OFFBOARDED').length, 'offboarded'],
    ]
    const maxPeople = Math.max(1, ...workforce.map(([, count]) => count))
    const setupTasks = [
      { id: 'profile', label: 'Complete company profile', detail: 'Country and time zone', done: Boolean(data.companyProfile?.country && data.companyProfile?.timezone), route: 'organization' },
      { id: 'organization', label: 'Set up your organization', detail: 'Departments, teams, or locations', done: Boolean((data.organization?.departments || []).length + (data.organization?.teams || []).length + (data.organization?.locations || []).length), route: 'organization' },
      { id: 'team', label: 'Invite your first team members', detail: 'Managers and Employees', done: people.some((person) => ['MANAGER', 'EMPLOYEE'].includes(person.role)), route: 'people' },
      { id: 'leave', label: 'Configure leave policies', detail: 'Allowances and accrual', done: (data.policies || []).length > 0, route: 'leave-policies' },
    ]
    const openInvitations = (data.invitations || []).filter((invite) => invite.status !== 'ACCEPTED').length
    const completedTasks = setupTasks.filter((task) => task.done).length
    return <div className="dashboard">
      <section className="dashboard-hero company-hero">
        <div><span className="eyebrow">{user.companyName || 'COMPANY WORKSPACE'}</span>
          <h2>{greeting}, {user.name.split(' ')[0]}.</h2>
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
        <Panel title="Needs attention">
          {pendingReviews.length ? <div className="dashboard-list">{pendingReviews.slice(0, 4).map((item) => <button className="dashboard-list-item" key={item.id} onClick={() => navigate('reviews')}>
            <span className="list-avatar">{Array.from(item.employeeName || '?')[0]}</span><span><strong>{item.employeeName}</strong><small>{item.typeName} · {dateRange(item)}</small></span><span className="list-arrow">›</span>
          </button>)}</div> : <p className="dashboard-empty">You’re all caught up on approvals.</p>}
          {openInvitations > 0 && <div className="dashboard-list"><button className="dashboard-list-item" onClick={() => navigate('people')}><span className="request-mark pending" aria-hidden="true">!</span><span><strong>{openInvitations} team member{openInvitations === 1 ? '' : 's'} awaiting setup</strong><small>Generate and share an account setup link</small></span><span className="list-arrow">›</span></button></div>}
          {onboardingCount > 0 && <button className="dashboard-callout" onClick={() => navigate('people')}><span className="callout-icon">↗</span><span><strong>{onboardingCount} teammate{onboardingCount === 1 ? '' : 's'} in onboarding</strong><small>Review profiles and onboarding progress</small></span><span className="list-arrow">›</span></button>}
        </Panel>
        <Panel title="Workforce" description="Current employment status across your company.">
          <div className="workforce-bars">{workforce.map(([label, count, kind]) => <div className="workforce-row" key={label}>
            <div><span>{label}</span><strong>{count}</strong></div><span className="bar-track"><i className={`bar-fill ${kind}`} style={{ width: `${Math.max(count ? 7 : 0, count / maxPeople * 100)}%` }} /></span>
          </div>)}</div>
          <button className="inline-link" onClick={() => navigate('people')}>Open team directory <span>→</span></button>
        </Panel>
        <Panel title="Company setup checklist">
          <div className="setup-checklist-progress">
            <span>{completedTasks} of {setupTasks.length} complete</span>
            <progress aria-label="Company setup progress" value={completedTasks} max={setupTasks.length} />
          </div>
          <div className="dashboard-list">{setupTasks.map((task) => <button className="dashboard-list-item" key={task.id} onClick={() => navigate(task.route)}>
            <span className={`request-mark ${task.done ? 'approved' : 'pending'}`} aria-hidden="true">{task.done ? '✓' : '·'}</span><span><strong>{task.label}</strong><small>{task.done ? 'Complete' : task.detail}</small></span><span className="list-arrow">›</span>
          </button>)}</div>
        </Panel>
        <Panel title="Coming up" description="Next company holidays.">
          {upcomingHolidays.length ? <div className="dashboard-list">{upcomingHolidays.map((day) => <div className="dashboard-list-item static" key={day.id}>
            <span className="date-tile"><strong>{new Date(`${day.date}T00:00:00Z`).getUTCDate()}</strong><small>{new Intl.DateTimeFormat(undefined, { month: 'short', timeZone: 'UTC' }).format(new Date(`${day.date}T00:00:00Z`))}</small></span><span><strong>{day.name}</strong><small>{formatDate(day.date)}</small></span>
          </div>)}</div> : <p className="dashboard-empty">No upcoming holidays yet. Add your company calendar.</p>}
          <button className="inline-link" onClick={() => navigate('holidays')}>View calendar <span>→</span></button>
        </Panel>
        <MyOnboardingTasks tasks={data.onboardingTasks} refresh={refresh} />
        <Panel title="Quick access" description="Jump into the tools you use to run your team.">
          <div className="dashboard-shortcuts">{[
            ['Organization', 'organization', '▥'], ['Leave policies', 'leave-policies', '◧'], ['Company audit log', 'audit', '≡'],
          ].map(([label, route, icon]) => <button key={route} onClick={() => navigate(route)}><span>{icon}</span>{label}<b>→</b></button>)}</div>
        </Panel>
      </div>
    </div>
  }

  if (user.role === 'OWNER') return <div className="dashboard">
    <section className="dashboard-hero company-hero"><div><span className="eyebrow">WORKHARBOR PLATFORM</span><h2>{greeting}, {user.name.split(' ')[0]}.</h2><p>Monitor company workspaces across the platform.</p>
      <div className="dashboard-hero-actions"><button className="primary" onClick={() => navigate('companies')}>View companies</button></div></div><div className="hero-mark" aria-hidden="true"><span>✳</span><i /><i /><i /></div></section>
    <section className="dashboard-stats"><DashboardStat icon="▤" label="Companies" value={(data.companies || []).length} detail="Registered workspaces" onClick={() => navigate('companies')} /></section>
    <Panel title="Recently registered companies"><Table headings={['Company', 'Registered on', 'Members']} empty="No companies have registered yet."
      rows={(data.companies || []).slice(0, 5).map((company) => ({ id: company.id, cells: [company.name, formatDate(company.createdOn), company.peopleCount] }))} /></Panel>
  </div>

  if (user.role === 'MANAGER' && !personalView) return <div className="dashboard">
    <section className="dashboard-hero company-hero">
      <div><span className="eyebrow">MANAGER WORKSPACE</span>
        <h2>{greeting}, {user.name.split(' ')[0]}.</h2>
        <p>Manage your direct reports, leave approvals, and team attendance.</p>
        <div className="dashboard-hero-actions">
          <button className="primary" onClick={() => navigate('reviews')}>Review requests</button>
          <button className="hero-secondary" onClick={() => navigate('people')}>View my team</button>
        </div>
      </div>
    </section>
    <section className="dashboard-stats" aria-label="Team overview">
      <DashboardStat icon="◎" label="Direct reports" value={data.people.length} detail="Team directory" onClick={() => navigate('people')} />
      <DashboardStat icon="✓" label="Pending approvals" value={pendingReviews.length} detail="Leave requests" onClick={() => navigate('reviews')} />
      <DashboardStat icon="◷" label="Team attendance" value="→" detail="Review monthly records" onClick={() => navigate('attendance')} />
    </section>
    <Panel title="Team requests">
      <Table headings={['Employee', 'Leave type', 'Dates']} empty="No team requests need your attention."
        rows={pendingReviews.slice(0, 5).map((item) => ({
          id: item.id, cells: [item.employeeName, item.typeName, dateRange(item)],
        }))} />
    </Panel>
    <MyOnboardingTasks tasks={data.onboardingTasks} refresh={refresh} />
  </div>

  const balances = data.balances || []
  const totalAvailable = balances.reduce((sum, item) => sum + Number(item.available || 0), 0)
  const status = user.employmentStatus === 'ON_LEAVE' ? 'Currently on leave' : user.employmentStatus === 'ONBOARDING' ? 'Onboarding' : 'Active team member'
  const activeRequests = (data.leave || []).filter((item) => item.status === 'PENDING' || item.status === 'APPROVED').slice(0, 4)
  return <div className="dashboard">
    <section className="dashboard-hero employee-hero"><div><span className="eyebrow">{user.companyName || 'YOUR WORKSPACE'}</span>
      <h2>{greeting}, {user.name.split(' ')[0]}.</h2><p>{status}. Here’s your personal workspace at a glance.</p>
      <div className="dashboard-hero-actions">{canRequestLeave && <button className="primary" disabled={user.employmentStatus !== 'ACTIVE'} onClick={() => onRequest(today)}>Request time off</button>}
        <button className="hero-secondary" onClick={() => navigate('profile')}>View my profile</button></div>
    </div><div className="hero-mark employee-mark" aria-hidden="true"><span>✦</span><i /><i /><i /></div></section>

    <section className="dashboard-stats" aria-label="Your overview">
      {canRequestLeave && <DashboardStat icon="◷" label="Pending requests" value={pendingLeave.length} detail="Waiting for a decision" onClick={() => navigate('leave')} />}
      <DashboardStat icon="◫" label="Available leave" value={Number.isInteger(totalAvailable) ? totalAvailable : totalAvailable.toFixed(1)} detail="Days across your policies" onClick={() => navigate('balances')} />
      <DashboardStat icon="▦" label="Next holiday" value={upcomingHolidays[0] ? formatDate(upcomingHolidays[0].date) : '—'} detail={upcomingHolidays[0]?.name || 'Nothing scheduled'} onClick={() => navigate('holidays')} />
    </section>

    <div className="dashboard-grid employee-grid">
      <MyOnboardingTasks tasks={data.onboardingTasks} refresh={refresh} />
      {canRequestLeave && <Panel title="My leave" description="Keep track of the requests you’ve submitted.">
        {activeRequests.length ? <div className="dashboard-list">{activeRequests.map((item) => <div className="dashboard-list-item static" key={item.id}>
          <span className={`request-mark ${item.status.toLowerCase()}`}>{item.status === 'APPROVED' ? '✓' : '…'}</span><span><strong>{item.typeName}</strong><small>{dateRange(item)}</small></span><span className={`badge ${item.status.toLowerCase()}`}>{statusLabel(item.status)}</span>
        </div>)}</div> : <p className="dashboard-empty">No active leave requests. Your recent requests will appear here.</p>}
        <button className="inline-link" onClick={() => navigate('leave')}>View all leave <span>→</span></button>
      </Panel>}
      <Panel title="Your leave balance" description="Available days across your leave policies.">
        {balances.length ? <div className="balance-summary">{balances.slice(0, 4).map((balance) => <div key={balance.leaveTypeId}><span>{balance.name}</span><strong>{Number(balance.available).toFixed(Number(balance.available) % 1 ? 1 : 0)} <small>days</small></strong><span className="balance-track"><i style={{ width: `${Math.min(100, Math.max(0, Number(balance.available) / Math.max(1, Number(balance.accrued)) * 100))}%` }} /></span></div>)}</div>
          : <p className="dashboard-empty">Your leave balance will appear once your company sets up leave policies.</p>}
        <button className="inline-link" onClick={() => navigate('balances')}>View balances <span>→</span></button>
      </Panel>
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

function EmployeeRecord({ employee, managers, people, currentUser, managerMode = false, close, refreshPeople, salaryManagementEnabled = false }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [offerLetterError, setOfferLetterError] = useState('')
  const [generatingOfferLetter, setGeneratingOfferLetter] = useState(false)
  const [acceptanceSetupUrl, setAcceptanceSetupUrl] = useState('')
  const [acceptanceSetupNotice, setAcceptanceSetupNotice] = useState('')
  const [revision, setRevision] = useState(0)
  const refresh = () => setRevision((value) => value + 1)
  useEffect(() => {
    let active = true
    const id = employee.id
    if (managerMode) {
      Promise.all([api(`/people/${id}/profile`), api(`/people/${id}/tasks`), api(`/people/${id}/reviews`)]).then(([profile, tasks, reviews]) => {
        if (active) {
          setData({ profile, tasks, reviews })
          setError('')
        }
      }).catch((failure) => { if (active) setError(failure.message) })
      return () => { active = false }
    }
    const salaryRequests = salaryManagementEnabled
      ? [api(`/people/${id}/salary-revisions`), api(`/people/${id}/pay-components`)]
      : [Promise.resolve([]), Promise.resolve([])]
    Promise.all([
      api(`/people/${id}/profile`), api(`/people/${id}/tasks`), api(`/people/${id}/documents`),
      api(`/people/${id}/balances`), api(`/people/${id}/goals`), api(`/people/${id}/reviews`),
      api(`/people/${id}/development`), api(`/people/${id}/history`), api(`/people/${id}/absences`), api('/organization'), api('/leave-types'),
      ...salaryRequests,
    ]).then(([profile, tasks, documents, balances, goals, reviews, development, history, absences, organization, types, salaryRevisions, payComponents]) => {
      if (active) { setData({ profile, tasks, documents, balances, goals, reviews, development, history, absences, organization, types, salaryRevisions, payComponents }); setError('') }
    }).catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [employee.id, revision, managerMode, salaryManagementEnabled])
  if (error) return <Panel title={`HR record · ${employee.name}`}><p className="feedback error" role="alert">{error}</p><button className="secondary" onClick={close}>Back to directory</button></Panel>
  if (!data) return <p role="status" className="muted">Loading employee record…</p>
  const { profile, organization, types } = data
  const offerLetter = (data.documents || []).find((document) => document.category === 'OFFER_LETTER')
  const offerAcceptance = (data.history || []).find((event) => event.eventType === 'OFFER_ACCEPTED')
  const offerEffectiveDate = employee.startDate || localToday()
  const salaryReadyForOffer = (data.salaryRevisions || []).some((item) => item.effectiveFrom <= offerEffectiveDate)
  if (managerMode) return <ManagerEmployeeRecord employee={employee} profile={profile} tasks={data.tasks} reviews={data.reviews}
    currentUser={currentUser} close={close} refresh={refresh} />
  async function generateOfferLetter() {
    setGeneratingOfferLetter(true)
    setOfferLetterError('')
    try {
      await api(`/people/${employee.id}/offer-letter/generate`, { method: 'POST', body: {} })
      refresh()
    } catch (failure) {
      setOfferLetterError(failure.message)
    } finally {
      setGeneratingOfferLetter(false)
    }
  }
  return <>
    <div className="record-toolbar"><button className="secondary" onClick={close}>← Team directory</button><span className={`badge employee-${employee.employmentStatus.toLowerCase()}`}>{employee.employmentStatus.replace('_', ' ')}</span></div>
    {salaryManagementEnabled && <Panel title="Offer and acceptance" description="The Company Owner issues the offer, records the acceptance date, and then shares the employee’s account setup link.">
      <div className="panel-inset offer-letter-panel">
        {offerLetter ? <OfferLetterDownload id={offerLetter.id} detail={offerLetter.fileName} />
          : salaryReadyForOffer ? <button className="primary" disabled={generatingOfferLetter} onClick={generateOfferLetter}>{generatingOfferLetter ? 'Generating…' : 'Generate offer letter'}</button>
            : <p className="muted">Add a starting salary effective on or before the employee’s start date to generate the offer letter.</p>}
        {offerLetterError && <p className="feedback error" role="alert">{offerLetterError}</p>}
        {offerLetter && !offerAcceptance && employee.employmentStatus === 'ONBOARDING' && <>
          <p className="muted">When the employee accepts, record the date below. WorkHarbor will then create a fresh one-time setup link.</p>
          <ActionForm className="panel-form" button="Record acceptance & create setup link"
            onSuccess={(result) => { setAcceptanceSetupUrl(result.setupUrl || ''); setAcceptanceSetupNotice(result.setupMessage || 'Acceptance recorded.'); refresh() }}
            onSave={(body) => api(`/people/${employee.id}/offer-acceptance`, { method: 'POST', body: { acceptedOn: body.acceptedOn } })}>
            <Field label="Date accepted" name="acceptedOn" type="date" defaultValue={localToday()} max={localToday()} />
          </ActionForm>
        </>}
        {offerAcceptance && <>
          <p className="feedback success" role="status">Accepted on {formatDate(offerAcceptance.effectiveOn)}.</p>
          {acceptanceSetupNotice && <p className={acceptanceSetupUrl ? 'feedback success' : 'feedback'} role="status">{acceptanceSetupNotice}</p>}
          {acceptanceSetupUrl ? <SetupLinkCard url={acceptanceSetupUrl} email={employee.email} />
            : !acceptanceSetupNotice && <p className="muted">If the employee still needs to set a password, generate a link from Team setup links.</p>}
          <p className="muted">Optional signed copy: upload it under “Signed offer acceptance” in Secure documents.</p>
        </>}
      </div>
    </Panel>}
    <Panel title={`Employee record · ${employee.name}`} description={`${employee.jobTitle || 'Employee'} · ${employee.email}`}>
      <dl className="profile-details"><div><dt>Reports to</dt><dd>{employee.managerName || '—'}</dd></div><div><dt>Start date</dt><dd>{employee.startDate ? formatDate(employee.startDate) : '—'}</dd></div>
        <div><dt>Offboarded</dt><dd>{employee.endDate ? formatDate(employee.endDate) : '—'}</dd></div><div><dt>Reason</dt><dd>{employee.offboardingReason || '—'}</dd></div></dl>
      <ActionForm className="panel-form" button="Save employee record" onSuccess={refresh}
        onSave={(body) => api(`/people/${employee.id}/profile`, { method: 'PATCH', body: { ...body,
          departmentId: body.departmentId || null, teamId: body.teamId || null, locationId: body.locationId || null,
          probationEndDate: body.probationEndDate || null } })}>
        <div className="form-grid">
          <Field label="Employment type"><select name="employmentType" defaultValue={profile.employmentType || 'FULL_TIME'}>{['FULL_TIME','PART_TIME','CONTRACTOR','INTERN','TEMPORARY'].map((type) => <option key={type} value={type}>{type.replace('_',' ')}</option>)}</select></Field>
          <Field label="Department"><select name="departmentId" defaultValue={profile.departmentId || ''}><option value="">None</option>{organization.departments.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
          <Field label="Team"><select name="teamId" defaultValue={profile.teamId || ''}><option value="">None</option>{organization.teams.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
          <Field label="Location"><select name="locationId" defaultValue={profile.locationId || ''}><option value="">None</option>{organization.locations.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
          <Field label="Probation ends" name="probationEndDate" type="date" defaultValue={profile.probationEndDate || ''} required={false} />
          <Field label="Personal email" name="personalEmail" type="email" maxLength={254} defaultValue={profile.personalEmail || ''} required={false} />
          <Field label="Phone" name="phone" type="tel" maxLength={40} defaultValue={profile.phone || ''} required={false} />
          <Field label="Emergency contact" name="emergencyContactName" maxLength={120} defaultValue={profile.emergencyContactName || ''} required={false} />
          <Field label="Emergency phone" name="emergencyContactPhone" type="tel" maxLength={40} defaultValue={profile.emergencyContactPhone || ''} required={false} />
        </div>
        <Field label="Address" name="address" maxLength={500} defaultValue={profile.address || ''} required={false} />
      </ActionForm>
    </Panel>
    {salaryManagementEnabled && <SalaryRevisionPanel employee={employee} profile={profile} revisions={data.salaryRevisions}
      components={data.payComponents.filter((item) => item.active)} refresh={refresh} />}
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
    <Panel title="Onboarding checklist"><ActionForm className="panel-form" button="Add checklist item" onSuccess={refresh}
      onSave={(body) => api(`/people/${employee.id}/tasks`, { method: 'POST', body: { ...body, dueDate: body.dueDate || null } })}>
      <div className="form-grid"><Field label="Type"><select name="taskType"><option value="TASK">Task</option><option value="DOCUMENT">Required document</option></select></Field>
        <Field label="Task or document" name="title" maxLength={160} /><Field label="Due date" name="dueDate" type="date" required={false} />
        <Field label="Responsible person"><select name="assigneeId" defaultValue={employee.id}>{people.filter((person) => person.employmentStatus !== 'OFFBOARDED').map((person) => <option key={person.id} value={person.id}>{person.name} · {roleNames[person.role]}</option>)}</select></Field></div>
      <Field label="Instructions" name="description" maxLength={500} required={false} />
      <p className="muted setup-note">Examples: prepare a laptop and work email, grant Git or project-tool access, complete policy acknowledgement, schedule orientation, or collect tax and bank documents.</p>
    </ActionForm><Table headings={['Checklist item','Responsible','Due','Completed','Action']} empty="No onboarding tasks."
      rows={data.tasks.map((task) => ({ id: task.id, cells: [<><span className="badge">{task.taskType === 'DOCUMENT' ? 'Document' : 'Task'}</span> {task.title}<small className="cell-detail">{task.description}</small></>, task.assignedToName || '—', task.dueDate ? formatDate(task.dueDate) : '—', task.completedAt ? auditTime.format(new Date(task.completedAt)) : 'No',
        <button className="text-button" onClick={async () => { await api(`/people/${employee.id}/tasks/${task.id}`, { method: 'PATCH', body: { completed: !task.completedAt } }); refresh() }}>{task.completedAt ? 'Reopen' : 'Mark complete'}</button>] }))} />
    </Panel>
    <Panel title="Secure documents"><DocumentUpload employeeId={employee.id} refresh={refresh} allowOfferDocuments={salaryManagementEnabled} />
      <Table headings={['File','Type','Retention','Download']} empty="No employee documents."
        rows={data.documents.map((doc) => ({ id: doc.id, cells: [doc.fileName, documentLabels[doc.category], doc.retentionUntil ? formatDate(doc.retentionUntil) : '—', <DocumentDownload doc={doc} />] }))} />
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

function ManagerEmployeeRecord({ employee, profile, tasks, reviews, currentUser, close, refresh }) {
  const [taskError, setTaskError] = useState('')
  async function setTaskCompleted(task, completed) {
    setTaskError('')
    try {
      await api(`/people/${employee.id}/tasks/${task.id}`, { method: 'PATCH', body: { completed } })
      refresh()
    } catch (failure) { setTaskError(failure.message) }
  }
  return <>
    <div className="record-toolbar"><button className="secondary" onClick={close}>← Team directory</button><span className={`badge employee-${employee.employmentStatus.toLowerCase()}`}>{employee.employmentStatus.replace('_', ' ')}</span></div>
    <Panel title={`Employee profile · ${employee.name}`} description="Team details for your direct report. Salary and payroll details are not available in the Manager workspace.">
      <dl className="profile-details">
        <div><dt>Work email</dt><dd>{employee.email}</dd></div><div><dt>Job title</dt><dd>{employee.jobTitle || '—'}</dd></div>
        <div><dt>Department</dt><dd>{profile.department || employee.department || '—'}</dd></div><div><dt>Reports to</dt><dd>{employee.managerName || currentUser?.name || '—'}</dd></div>
        <div><dt>Start date</dt><dd>{employee.startDate ? formatDate(employee.startDate) : '—'}</dd></div>
        <div><dt>Employment type</dt><dd>{profile.employmentType?.replace('_', ' ') || '—'}</dd></div>
        <div><dt>Team</dt><dd>{profile.team || '—'}</dd></div><div><dt>Location</dt><dd>{profile.location || '—'}</dd></div>
        <div><dt>Probation ends</dt><dd>{profile.probationEndDate ? formatDate(profile.probationEndDate) : '—'}</dd></div>
      </dl>
    </Panel>
    <Panel title="Onboarding checklist" description="Assign a task to yourself or this Employee, set a due date, and track completion.">
      {taskError && <p className="feedback error" role="alert">{taskError}</p>}
      <ActionForm className="panel-form" button="Add checklist item" onSuccess={refresh}
        onSave={(body) => api(`/people/${employee.id}/tasks`, { method: 'POST', body: { ...body, dueDate: body.dueDate || null } })}>
        <div className="form-grid">
          <Field label="Type"><select name="taskType"><option value="TASK">Task</option><option value="DOCUMENT">Required document</option></select></Field>
          <Field label="Task or document" name="title" maxLength={160} />
          <Field label="Due date" name="dueDate" type="date" required={false} />
          <Field label="Responsible person"><select name="assigneeId" defaultValue={employee.id}>
            <option value={employee.id}>{employee.name} · Employee</option>
            {currentUser && <option value={currentUser.id}>{currentUser.name} · Manager</option>}
          </select></Field>
        </div>
        <Field label="Instructions" name="description" maxLength={500} required={false} />
        <p className="muted setup-note">Examples: prepare a laptop and work email, grant Git or project-tool access, schedule a team introduction, complete a policy acknowledgement, or collect a required document.</p>
      </ActionForm>
      <Table headings={['Checklist item', 'Responsible', 'Due', 'Completed', 'Action']} empty="No onboarding tasks."
        rows={tasks.map((task) => ({ id: task.id, cells: [<><span className="badge">{task.taskType === 'DOCUMENT' ? 'Document' : 'Task'}</span> {task.title}<small className="cell-detail">{task.description}</small></>,
          task.assignedToName || '—', task.dueDate ? formatDate(task.dueDate) : '—', task.completedAt ? auditTime.format(new Date(task.completedAt)) : 'No',
          task.assignedToId === currentUser?.id
            ? <button className="text-button" onClick={() => setTaskCompleted(task, !task.completedAt)}>{task.completedAt ? 'Reopen' : 'Mark complete'}</button>
            : <span className="muted">{task.completedAt ? 'Complete' : `Assigned to ${task.assignedToName || 'another user'}`}</span>] }))} />
    </Panel>
    <Panel title="Performance reviews" description="Record and review feedback for your direct report.">
      <ActionForm className="panel-form" button="Record review" onSuccess={refresh}
        onSave={(body) => api(`/people/${employee.id}/reviews`, { method: 'POST', body: { ...body, rating: body.rating ? Number(body.rating) : null } })}>
        <div className="form-grid"><Field label="Period start" name="periodStart" type="date" /><Field label="Period end" name="periodEnd" type="date" />
          <Field label="Rating (0–5)" name="rating" type="number" min="0" max="5" step="0.1" required={false} /></div>
        <Field label="Summary" name="summary" maxLength={2000} />
      </ActionForm>
      <Table headings={['Period', 'Reviewer', 'Rating', 'Summary']} empty="No reviews."
        rows={reviews.map((review) => ({ id: review.id, cells: [`${formatDate(review.periodStart)} – ${formatDate(review.periodEnd)}`, review.reviewerName, review.rating ?? '—', review.summary] }))} />
    </Panel>
  </>
}

function PeopleCsvImport({ refresh }) {
  const [rows, setRows] = useState([])
  const [errors, setErrors] = useState([])
  const [fileName, setFileName] = useState('')
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [setupLinks, setSetupLinks] = useState([])
  async function loadFile(file) {
    setRows([]); setErrors([]); setMessage(''); setSetupLinks([]); setFileName(file?.name || '')
    if (!file) return
    if (file.size > 2 * 1024 * 1024) { setErrors(['CSV must be 2 MB or smaller.']); return }
    const matrix = parseCsv(await file.text())
    if (matrix.length < 2) { setErrors(['Add a header row and at least one team member.']); return }
    const aliases = { manager_email: 'managerEmail', manageremail: 'managerEmail', start_date: 'startDate', startdate: 'startDate', job_title: 'jobTitle', jobtitle: 'jobTitle', monthly_salary: 'monthlySalary', salary_currency: 'salaryCurrency' }
    const headers = matrix[0].map((header) => {
      const normalized = header.trim().replace(/\s+/g, '_').toLowerCase()
      return aliases[normalized] || normalized
    })
    const required = ['name', 'email', 'role']
    if (required.some((header) => !headers.includes(header))) { setErrors(['Required CSV columns are: name, email, role. Optional columns: managerEmail, startDate, jobTitle, department, monthlySalary, salaryCurrency.']); return }
    const errorsForRows = []
    const emailSeen = new Set()
    const parsed = matrix.slice(1).map((cells, index) => {
      const source = Object.fromEntries(headers.map((header, column) => [header, (cells[column] || '').trim()]))
      const roleValue = source.role.toUpperCase()
      const role = roleValue === 'MANAGER' ? 'MANAGER' : roleValue === 'EMPLOYEE' ? 'EMPLOYEE' : ''
      const person = { name: source.name, email: source.email.toLowerCase(), role, managerEmail: source.managerEmail || null,
        startDate: source.startDate || null, jobTitle: source.jobTitle || null, department: source.department || null,
        monthlySalary: source.monthlySalary ? Number(source.monthlySalary) : null,
        salaryCurrency: source.monthlySalary ? (source.salaryCurrency || 'INR').toUpperCase() : null }
      const line = index + 2
      if (!person.name || !person.email || !role) errorsForRows.push(`Row ${line}: name, valid email, and role (MANAGER or EMPLOYEE) are required.`)
      if (person.email && emailSeen.has(person.email)) errorsForRows.push(`Row ${line}: duplicate email ${person.email}.`)
      emailSeen.add(person.email)
      if (role === 'EMPLOYEE' && (!person.startDate || !person.jobTitle || !person.department)) errorsForRows.push(`Row ${line}: Employees need startDate, jobTitle, and department.`)
      if (person.startDate && !/^\d{4}-\d{2}-\d{2}$/.test(person.startDate)) errorsForRows.push(`Row ${line}: startDate must use YYYY-MM-DD.`)
      if (source.monthlySalary && (!/^\d+(\.\d{1,2})?$/.test(source.monthlySalary) || Number(source.monthlySalary) <= 0)) errorsForRows.push(`Row ${line}: monthlySalary must be a positive amount with up to two decimal places.`)
      if (source.salaryCurrency && !/^[A-Za-z]{3}$/.test(source.salaryCurrency)) errorsForRows.push(`Row ${line}: salaryCurrency must be a three-letter code such as INR.`)
      if (source.salaryCurrency && !source.monthlySalary) errorsForRows.push(`Row ${line}: salaryCurrency requires monthlySalary.`)
      return person
    })
    if (parsed.length > 100) errorsForRows.push('Import is limited to 100 people per file.')
    setRows(parsed); setErrors(errorsForRows)
  }
  async function confirmImport() {
    if (!window.confirm(`Create ${rows.length} accounts? Manager setup links will be ready now; Employee setup links are created after the Owner records offer acceptance.`)) return
    setBusy(true); setMessage('')
    setSetupLinks([])
    try {
      const result = await api('/people/import', { method: 'POST', body: { people: rows } })
      setMessage(`${result.created} accounts created. Offer letters were generated for members with a starting salary. For an Employee without an offer, add salary and generate the offer from their HR record. Record acceptance to create each Employee setup link; Manager links are ready below.`)
      setSetupLinks(result.setupLinks || [])
      setRows([]); setFileName(''); refresh()
    } catch (failure) { setErrors([failure.message]) }
    finally { setBusy(false) }
  }
  return <Panel title="Import team members from CSV" description="Preview and correct the rows first. Each imported member with a starting monthly salary receives an offer letter PDF, saved to their employee documents and available to download below.">
    <p><a href="/employee-import-template.csv" download>Download the CSV template</a></p>
    <Field label="CSV file"><input type="file" accept=".csv,text/csv" onChange={(event) => loadFile(event.target.files?.[0]).catch((failure) => setErrors([failure.message]))} /></Field>
    {fileName && <p className="muted">Previewing {fileName} · {rows.length} row(s)</p>}
    {errors.length > 0 && <div className="feedback error" role="alert"><strong>Fix these import issues before continuing</strong><ul>{errors.map((error, index) => <li key={index}>{error}</li>)}</ul></div>}
    {message && <p className="feedback success" role="status">{message}</p>}
    {setupLinks.length > 0 && <div className="setup-links-list">{setupLinks.map((item) => <SetupLinkCard key={item.email} email={item.email} url={item.setupUrl} offerLetterDocumentId={item.offerLetterDocumentId} />)}</div>}
    {rows.length > 0 && <Table headings={['Name','Email','Role','Manager email','Start date','Job title','Department','Starting monthly salary']} empty=""
      rows={rows.map((person, index) => ({ id: `${person.email}-${index}`, cells: [person.name,person.email,roleNames[person.role] || 'Invalid role',person.managerEmail || 'Company Owner',person.startDate || '—',person.jobTitle || '—',person.department || '—',person.monthlySalary == null ? 'Not set' : `${person.salaryCurrency} ${Number(person.monthlySalary).toFixed(2)}`] }))} />}
    {rows.length > 0 && <button className="primary" disabled={busy || errors.length > 0} onClick={confirmImport}>{busy ? 'Importing…' : `Confirm import of ${rows.length} people`}</button>}
  </Panel>
}

function InvitationPanel({ list, refresh }) {
  const [working, setWorking] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [setupUrl, setSetupUrl] = useState('')
  async function resend(item) {
    setWorking(item.id); setError(''); setNotice(''); setSetupUrl('')
    try {
      const result = await api(`/invitations/${item.id}/resend`, { method: 'POST', body: {} })
      setSetupUrl(result.setupUrl)
      setNotice(`A new setup link is ready for ${item.email}. Copy and share it directly.`)
      refresh()
    }
    catch (failure) { setError(failure.message) }
    finally { setWorking(null) }
  }
  return <Panel title="Team setup links" description="Generate and share a one-time password setup link. Record an Employee’s offer acceptance first. WorkHarbor does not send email during development.">
    {error && <p className="feedback error" role="alert">{error}</p>}
    {notice && <p className="feedback success" role="status">{notice}</p>}
    {setupUrl && <SetupLinkCard url={setupUrl} />}
    <Table headings={['Team member','Role','Account setup','Link generated','Action']} empty="Add a Manager or Employee to generate a setup link."
      rows={list.map((item) => ({ id: item.id, cells: [item.name, roleNames[item.role] || item.role, item.status === 'ACCEPTED' ? 'Password set' : 'Needs password setup', item.linkGeneratedAt ? auditTime.format(new Date(item.linkGeneratedAt)) : 'Not generated', item.status === 'ACCEPTED' ? 'Complete' : item.role === 'EMPLOYEE' && !item.offerAccepted ? 'Awaiting offer acceptance' : <button className="text-button" disabled={working === item.id} onClick={() => resend(item)}>{working === item.id ? 'Generating…' : item.linkGeneratedAt ? 'Generate new link' : 'Generate setup link'}</button>] }))} />
  </Panel>
}

function People({ list, refresh, managerMode = false, organization, invitations = [], currentUser }) {
  const [role, setRole] = useState('MANAGER')
  const [employeeId, setEmployeeId] = useState(null)
  const [offboardingId, setOffboardingId] = useState(null)
  const [workingId, setWorkingId] = useState(null)
  const [actionError, setActionError] = useState('')
  const [setupUrl, setSetupUrl] = useState('')
  const [offerLetterDocumentId, setOfferLetterDocumentId] = useState(null)
  const [employeeSetupPending, setEmployeeSetupPending] = useState(false)
  const [recordId, setRecordId] = useState(null)
  const [roleChangeId, setRoleChangeId] = useState(null)
  const managers = list.filter((person) => person.role === 'MANAGER' && person.employmentStatus === 'ACTIVE')
  const companyOwner = list.find((person) => person.role === 'COMPANY_ADMIN')
  const employee = list.find((person) => person.id === employeeId)
  const offboardingEmployee = list.find((person) => person.id === offboardingId)
  const selectedRecord = list.find((person) => person.id === recordId)
  const roleChangePerson = list.find((person) => person.id === roleChangeId)
  const selectedRole = managerMode ? 'EMPLOYEE' : role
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
  if (selectedRecord) return <EmployeeRecord employee={selectedRecord} managers={managers} people={list} currentUser={currentUser}
    managerMode={managerMode} close={() => setRecordId(null)} refreshPeople={refresh} salaryManagementEnabled={!managerMode} />
  return <>
    <Panel title={managerMode ? 'Add an employee to your team' : 'Add a team member'} description="New employees enter onboarding. The Company Owner records offer acceptance before an Employee setup link is created. No email is sent during development.">
      <ActionForm className="panel-form onboarding-form" button={managerMode ? 'Add employee' : selectedRole === 'MANAGER' ? 'Add manager' : 'Add employee'} onSuccess={(result) => { setSetupUrl(result.setupUrl || ''); setOfferLetterDocumentId(result.offerLetterDocumentId || null); setEmployeeSetupPending(selectedRole === 'EMPLOYEE' && !result.setupUrl); setRole('MANAGER'); refresh() }}
        onSave={(body) => api('/people', { method: 'POST', body: { ...body, role: selectedRole,
          monthlySalary: body.monthlySalary ? Number(body.monthlySalary) : null,
          salaryCurrency: body.monthlySalary ? (body.salaryCurrency || 'INR').toUpperCase() : null } })}>
        <div className="form-grid onboarding-fields">
          <Field label="Full name" name="name" maxLength={120} /><Field label="Work email" name="email" type="email" maxLength={254} />
          {!managerMode && <Field label="Assign role"><select name="role" value={selectedRole} onChange={(event) => setRole(event.target.value)}>
            <option value="MANAGER">Manager</option><option value="EMPLOYEE">Employee</option>
          </select></Field>}
          {!managerMode && selectedRole === 'MANAGER' && <Field label="Start date" name="startDate" type="date" defaultValue={localToday()} />}
          {selectedRole === 'EMPLOYEE' && <h3>Position and reporting</h3>}
          {selectedRole === 'EMPLOYEE' && !managerMode && <Field label="Reporting manager"><select name="managerId" defaultValue={managers.length ? '' : companyOwner?.id || ''} required>
            {managers.length ? <option value="" disabled>Choose a manager</option> : null}
            {managers.map((person) => <option value={person.id} key={person.id}>{person.name} ({person.email})</option>)}
            {!managers.length && companyOwner && <option value={companyOwner.id}>{companyOwner.name} (temporary approver)</option>}
          </select></Field>}
          {selectedRole === 'EMPLOYEE' && <>
            <Field label="Planned start date" name="startDate" type="date" defaultValue={localToday()} />
            <Field label="Job title" name="jobTitle" maxLength={120} placeholder="e.g. Payroll specialist" />
            <Field label="Department" name="department" maxLength={120} placeholder="e.g. Finance" />
            {!managerMode && organization && <>
              <h3>Organization assignments <small>Optional</small></h3>
              <Field label="Department assignment"><select name="departmentId" defaultValue=""><option value="">Choose later</option>{organization.departments.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
              <Field label="Team assignment"><select name="teamId" defaultValue=""><option value="">Choose later</option>{organization.teams.map((item) => <option key={item.id} value={item.id}>{item.name}{item.detail ? ` · ${organization.departments.find((department) => department.id === item.detail)?.name || 'Department'}` : ''}</option>)}</select></Field>
              <Field label="Location assignment"><select name="locationId" defaultValue=""><option value="">Choose later</option>{organization.locations.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
            </>}
          </>}
          {!managerMode && <>
            <h3>Starting pay and offer letter</h3>
            <Field label="Starting monthly salary (optional)" name="monthlySalary" type="number" min="0.01" step="0.01" placeholder="e.g. 35000.00" />
            <Field label="Salary currency" name="salaryCurrency" maxLength={3} defaultValue="INR" />
            <p className="onboarding-note">Enter a starting salary to create the first salary revision and generate the offer letter PDF.</p>
          </>}
        </div>
        {!managerMode && selectedRole === 'EMPLOYEE' && !managers.length && <p className="muted">The Company Owner will temporarily receive this employee’s approvals. Reassign the employee to a Manager later from the team directory.</p>}
      </ActionForm>
      {setupUrl && <SetupLinkCard url={setupUrl} offerLetterDocumentId={offerLetterDocumentId} />}
      {employeeSetupPending && !offerLetterDocumentId && <p className="feedback success" role="status">The Employee’s account setup link will be generated after the Company Owner adds the salary, issues the offer letter, and records acceptance. Open their employee record to continue.</p>}
    </Panel>
    {managerMode && <Panel title="Your team"><Table headings={['Name','Email','Job title','Status','Record']} empty="You have not added any employees yet."
      rows={list.map((person) => ({ id: person.id, cells: [person.name, person.email, person.jobTitle || '—', person.employmentStatus.replace('_', ' '),
        <button className="text-button" onClick={() => setRecordId(person.id)}>Open record</button>] }))} /></Panel>}
    {managerMode ? null : <>
    <InvitationPanel list={invitations} refresh={refresh} />
    <PeopleCsvImport refresh={refresh} />
    <Panel title="Role access" description="Choose a role when creating an account. WorkHarbor applies that role’s permissions across the app and API.">
      <Table headings={['Feature','Company Owner','Manager','Employee']} empty=""
        rows={[
          { id: 'records', cells: ['Employee records','All company records','Assigned direct reports','Own profile'] },
          { id: 'approvals', cells: ['Leave approvals','Requests assigned to Owner','Requests assigned to Manager','None'] },
          { id: 'documents', cells: ['Employee documents','All employee files','Own files','Own files'] },
          { id: 'onboarding', cells: ['Onboarding tasks','All employees','Assigned direct reports','Own assigned tasks'] },
          { id: 'team-creation', cells: ['Add team members','Managers and Employees','Employees to own team','None'] },
          { id: 'company-settings', cells: ['Company settings and leave policies','Manage','No access','No access'] },
          { id: 'lifecycle', cells: ['Activate, transfer, and offboard','Manage company employees','No access','No access'] },
        ]} />
      <p className="muted">The Company Owner’s access cannot be reassigned. Owners can change Manager and Employee roles from the team directory. The server checks each role and record on every request.</p>
    </Panel>
    {roleChangePerson && <RoleChangePanel person={roleChangePerson} people={list}
      close={() => setRoleChangeId(null)} refresh={() => { setRoleChangeId(null); refresh() }} />}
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
    {offboardingEmployee && <Panel title={`Offboard ${offboardingEmployee.name}`} description="This records the employee’s exit, creates a full and final settlement draft, and starts the configured read-only payslip access period.">
      <ActionForm key={offboardingEmployee.id} className="panel-form" button="Confirm offboarding"
        onSuccess={() => { setOffboardingId(null); refresh() }}
        onSave={(body) => api(`/people/${offboardingEmployee.id}/lifecycle`, { method: 'PATCH', body: { ...body, status: 'OFFBOARDED' } })}>
        <div className="form-grid">
          <Field label="Last working day" name="effectiveDate" type="date" defaultValue={localToday()} min={offboardingEmployee.startDate || undefined} max={localToday()} />
          <Field label="Exit reason"><select name="exitReason" defaultValue="RESIGNATION"><option value="RESIGNATION">Resignation</option><option value="TERMINATION">Termination</option><option value="END_OF_CONTRACT">End of contract</option><option value="OTHER">Other</option></select></Field>
          <Field label="Notice period required (days)"><input name="noticePeriodDays" type="number" min="0" max="3650" defaultValue="0" /></Field>
          <Field label="Notice days served"><input name="noticeDaysServed" type="number" min="0" max="3650" defaultValue="0" /></Field>
          <Field label="Notice shortfall"><select name="noticeDecision" defaultValue="WAIVE"><option value="WAIVE">Waive recovery</option><option value="RECOVER">Recover from settlement</option></select></Field>
          <Field label="Notice pay from company (days)"><input name="noticePayDays" type="number" min="0" max="3650" defaultValue="0" /></Field>
          <Field label="Employment type"><select name="fixedTerm" defaultValue="false"><option value="false">Regular employee</option><option value="true">Fixed-term employee</option></select></Field>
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
          !['EMPLOYEE','MANAGER'].includes(person.role) ? '—' : <div className="row-actions">
            {person.role === 'EMPLOYEE' && <>
              <button className="text-button" aria-label={`Edit ${person.name}`} onClick={() => setEmployeeId(person.id)}>Edit</button>
              <button className="text-button" aria-label={`Open HR record for ${person.name}`} onClick={() => setRecordId(person.id)}>HR record</button>
              {person.employmentStatus === 'ONBOARDING' && (person.offerAccepted
                ? <button className="activate-employee" disabled={workingId === person.id || (person.startDate && person.startDate > localToday())}
                    aria-label={`Activate ${person.name}`} onClick={() => activate(person)}>{workingId === person.id ? 'Saving…' : 'Activate'}</button>
                : <span className="cell-detail">Awaiting offer acceptance</span>)}
              {['ACTIVE','ON_LEAVE'].includes(person.employmentStatus) && <button className="text-button danger" aria-label={`Offboard ${person.name}`}
                onClick={() => setOffboardingId(person.id)}>Offboard</button>}
            </>}
            {person.employmentStatus !== 'OFFBOARDED' && <button className="text-button" aria-label={`Change role for ${person.name}`} onClick={() => setRoleChangeId(person.id)}>Change role</button>}
          </div>,
        ] }))} />
    </Panel>
    </>}
  </>
}

function RoleChangePanel({ person, people, close, refresh }) {
  const [role, setRole] = useState(person.role)
  const owner = people.find((member) => member.role === 'COMPANY_ADMIN')
  const managers = people.filter((member) => member.role === 'MANAGER' && member.employmentStatus === 'ACTIVE' && member.id !== person.id)
  const reportCount = people.filter((member) => member.role === 'EMPLOYEE' && member.managerId === person.id && member.employmentStatus !== 'OFFBOARDED').length

  return <Panel title={`Change role: ${person.name}`} description="Role changes update this person’s access immediately.">
    <ActionForm className="panel-form" button="Save role" onSuccess={refresh}
      onSave={(body) => api(`/people/${person.id}/role`, { method: 'PATCH', body: { ...body, role } })}>
      <Field label="Assigned role"><select name="role" value={role} onChange={(event) => setRole(event.target.value)}>
        <option value="MANAGER">Manager</option><option value="EMPLOYEE">Employee</option>
      </select></Field>
      <p className="muted">{roleAccess[role]}</p>
      {person.role === 'MANAGER' && role === 'EMPLOYEE' && <>
        <Field label="New reporting manager for this person and their direct reports"><select name="replacementManagerId" defaultValue={owner?.id || ''} required>
          {owner && <option value={owner.id}>{owner.name} (Company Owner)</option>}
          {managers.map((manager) => <option value={manager.id} key={manager.id}>{manager.name} (Manager)</option>)}
        </select></Field>
        <div className="form-grid">
          <Field label="Employee start date" name="startDate" type="date" defaultValue={person.startDate || localToday()} />
          <Field label="Employee job title" name="jobTitle" maxLength={120} defaultValue={person.jobTitle || ''} />
          <Field label="Department" name="department" maxLength={120} defaultValue={person.department || ''} />
        </div>
        <p className="muted">Add the employee’s job details to complete the role change.</p>
        {reportCount > 0 && <p className="feedback">This Manager has {reportCount} direct report{reportCount === 1 ? '' : 's'}. Their active reports and pending leave approvals will be reassigned to the selected person.</p>}
      </>}
      {person.role === 'EMPLOYEE' && role === 'MANAGER' && <p className="muted">This person will become a Manager. Their reporting manager will be set to the Company Owner.</p>}
      <button type="button" className="text-button" onClick={close}>Cancel</button>
    </ActionForm>
  </Panel>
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

function SalaryRevisionPanel({ employee, profile, revisions, components, refresh }) {
  const [preview, setPreview] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [salaryComponents, setSalaryComponents] = useState(() => components.map((item) => ({
    name: item.name, componentType: item.componentType, monthlyAmount: String(item.monthlyAmount),
    statutoryCode: item.statutoryCode || '', countsAsWages: Boolean(item.countsAsWages),
  })))
  const currency = profile.salaryCurrency || 'INR'
  const formatMoney = (amount, code = currency) => amount == null ? '—'
    : new Intl.NumberFormat('en-IN', { style: 'currency', currency: code, minimumFractionDigits: 2 }).format(Number(amount))

  async function createPreview(event) {
    event.preventDefault()
    setBusy(true); setError(''); setNotice('')
    const values = formValues(event)
    const body = { effectiveFrom: values.effectiveFrom, monthlyAmount: Number(values.monthlyAmount), currency: values.currency,
      payFrequency: 'MONTHLY', reason: values.reason, previewedArrearsTotal: 0,
      components: salaryComponents.map((item) => ({ ...item, monthlyAmount: Number(item.monthlyAmount) })) }
    try {
      const result = await api(`/people/${employee.id}/salary-revisions/preview`, { method: 'POST', body })
      setPreview({ body, result })
    } catch (failure) { setError(failure.message); setPreview(null) }
    finally { setBusy(false) }
  }

  async function confirmRevision() {
    if (!preview) return
    setBusy(true); setError(''); setNotice('')
    try {
      await api(`/people/${employee.id}/salary-revisions`, { method: 'POST',
        body: { ...preview.body, previewedArrearsTotal: preview.result.totalArrears } })
      setPreview(null); setNotice('Salary revision recorded. Any backdated difference is queued as a named adjustment in a later payroll draft.')
      refresh()
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }

  function updateComponent(index, key, value) {
    setSalaryComponents((current) => current.map((item, position) => position === index
      ? { ...item, [key]: value, ...(key === 'componentType' && value !== 'EARNING' ? { countsAsWages: false } : {}) } : item))
    setPreview(null)
  }

  return <Panel title="Salary and effective-dated revisions" description="Only the Company Owner can create revisions. Pay uses the rate effective on each day of the payroll month; mid-month changes are prorated by calendar days.">
    <p className="muted">Current monthly base salary: <strong>{formatMoney(profile.salaryAmount)}</strong> · {profile.payFrequency || 'MONTHLY'}{profile.salaryAmount != null ? ` · ${profile.salaryCurrency || 'INR'}` : ''}</p>
    <p className="muted">Set the component amounts that should apply from this effective date. The saved revision keeps this component snapshot for payroll calculations and history.</p>
    <form className="panel-form" onSubmit={createPreview}>
      <div className="form-grid">
        <Field label="Effective from" name="effectiveFrom" type="date" defaultValue={localToday()} onChange={() => setPreview(null)} />
        <Field label="New monthly base salary" name="monthlyAmount" type="number" min="0.01" step="0.01" defaultValue={profile.salaryAmount ?? ''} onChange={() => setPreview(null)} />
        <Field label="Currency" name="currency" maxLength={3} defaultValue={profile.salaryCurrency || 'INR'} onChange={() => setPreview(null)} />
      </div>
      <div className="panel-inset">
        <h3>Monthly pay components</h3>
        {salaryComponents.map((component, index) => <div className="form-grid" key={`${index}-${component.name}`}>
          <Field label="Component name"><input value={component.name} maxLength={100} onChange={(event) => updateComponent(index, 'name', event.target.value)} /></Field>
          <Field label="Type"><select value={component.componentType} onChange={(event) => updateComponent(index, 'componentType', event.target.value)}>
            <option value="EARNING">Earning</option><option value="EMPLOYEE_DEDUCTION">Employee deduction</option><option value="EMPLOYER_CONTRIBUTION">Employer contribution</option>
          </select></Field>
          <Field label="Monthly amount"><input type="number" min="0" step="0.01" value={component.monthlyAmount} onChange={(event) => updateComponent(index, 'monthlyAmount', event.target.value)} /></Field>
          <Field label="Statutory code"><input value={component.statutoryCode} maxLength={20} onChange={(event) => updateComponent(index, 'statutoryCode', event.target.value)} /></Field>
          <Field label="Counts as wages"><select value={component.countsAsWages ? 'true' : 'false'} disabled={component.componentType !== 'EARNING'}
            onChange={(event) => updateComponent(index, 'countsAsWages', event.target.value === 'true')}>
            <option value="false">No</option><option value="true">Yes</option>
          </select></Field>
          <button type="button" className="text-button danger" aria-label={`Remove ${component.name || 'pay component'}`} onClick={() => {
            setSalaryComponents((current) => current.filter((_, position) => position !== index)); setPreview(null)
          }}>Remove component</button>
        </div>)}
        <button type="button" className="secondary" onClick={() => { setSalaryComponents((current) => [...current,
          { name: '', componentType: 'EARNING', monthlyAmount: '0.00', statutoryCode: '', countsAsWages: false }]); setPreview(null) }}>Add component</button>
      </div>
      <Field label="Reason"><textarea name="reason" maxLength={500} required rows={2} placeholder="Promotion, annual review, or correction" onChange={() => setPreview(null)} /></Field>
      <div className="form-actions"><button className="primary" disabled={busy}>{busy ? 'Working…' : 'Preview salary revision'}</button></div>
    </form>
    {error && <p className="feedback error" role="alert">{error}</p>}
    {notice && <p className="feedback success" role="status">{notice}</p>}
    {preview && <div className="panel-inset">
      <h3>Review before confirming</h3>
      <p>Effective {formatDate(preview.result.effectiveFrom)}: base changes from {formatMoney(preview.result.previousMonthlyAmount, preview.result.currency)} to {formatMoney(preview.result.proposedMonthlyAmount, preview.result.currency)}. {preview.result.componentCount} active component(s) will be retained in the revision.</p>
      <Table headings={['Component','Type','Monthly amount','Counts as wages']} empty="No components in this revision."
        rows={preview.body.components.map((item, index) => ({ id: `preview-${index}`, cells: [item.name, item.componentType.replace('_', ' ').toLowerCase(), formatMoney(item.monthlyAmount, preview.result.currency), item.countsAsWages ? 'Yes' : 'No'] }))} />
      <Table headings={['Paid month','Affected days','Previous monthly total','Revised monthly total','Arrears / recovery']} empty="No paid payroll months are affected."
        rows={preview.result.arrears.map((item) => ({ id: item.originalRunId, cells: [new Date(Date.UTC(item.periodYear, item.periodMonth - 1, 1)).toLocaleString(undefined, { month: 'long', year: 'numeric', timeZone: 'UTC' }), item.affectedDays,
          formatMoney(item.oldMonthlyTotal, preview.result.currency), formatMoney(item.revisedMonthlyTotal, preview.result.currency), formatMoney(item.impact, preview.result.currency)] }))} />
      <p><strong>Total adjustment preview: {formatMoney(preview.result.totalArrears, preview.result.currency)}</strong></p>
      <div className="form-actions"><button className="primary" disabled={busy} onClick={confirmRevision}>{busy ? 'Saving…' : 'Confirm salary revision'}</button>
        <button className="secondary" disabled={busy} onClick={() => setPreview(null)}>Cancel</button></div>
    </div>}
    <Table headings={['Effective from','Monthly base','Frequency','Components captured','Reason','Recorded']} empty="No salary revisions recorded."
      rows={revisions.map((item) => ({ id: item.id, cells: [formatDate(item.effectiveFrom), formatMoney(item.monthlyAmount, item.currency), item.payFrequency,
        item.components.length ? <ul className="compact-list">{item.components.map((component) => <li key={component.id}>{component.name} · {component.componentType.replace('_', ' ').toLowerCase()} · {formatMoney(component.monthlyAmount, item.currency)}{component.countsAsWages ? ' · counts as wages' : ''}</li>)}</ul> : 'No components',
        item.reason, auditTime.format(new Date(item.createdAt))] }))} />
  </Panel>
}

function BankDetailsPanel({ employeeId, employees = [], owner = false }) {
  const [selectedId, setSelectedId] = useState(employeeId || '')
  const [details, setDetails] = useState(null)
  const [requests, setRequests] = useState([])
  const [revealed, setRevealed] = useState(null)
  const [revealedRequestId, setRevealedRequestId] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)
  const companyPeople = employees.filter((person) => ['MANAGER', 'EMPLOYEE'].includes(person.role))
  useEffect(() => {
    if (employeeId) setSelectedId(employeeId)
    else if (owner && !selectedId && companyPeople.length) setSelectedId(companyPeople[0].id)
  }, [employeeId, owner, selectedId, companyPeople.length])
  useEffect(() => {
    let active = true
    if (!selectedId) { setDetails(null); return }
    api(`/people/${selectedId}/payroll-details`).then((result) => { if (active) setDetails(result) })
      .catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [selectedId])
  useEffect(() => {
    if (!owner) return
    let active = true
    api('/bank-details/change-requests').then((result) => { if (active) setRequests(result) })
      .catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [owner])
  async function revealCurrent() {
    setError('')
    try { setRevealedRequestId(''); setRevealed(await api(`/people/${selectedId}/payroll-details/reveal`, { method: 'POST', body: {} })) }
    catch (failure) { setError(failure.message) }
  }
  async function submit(event) {
    event.preventDefault(); setBusy(true); setError(''); setMessage('')
    const form = event.currentTarget
    const body = Object.fromEntries(new FormData(form))
    try {
      if (owner) {
        await api(`/people/${selectedId}/payroll-details`, { method: 'PUT', body })
        setMessage('Payroll details saved.')
      } else {
        await api(`/people/${selectedId}/payroll-details/change-request`, { method: 'POST', body })
        setMessage('Change request sent to the Company Owner for approval.')
      }
      form.reset(); setRevealed(null)
      setDetails(await api(`/people/${selectedId}/payroll-details`))
      if (owner) setRequests(await api('/bank-details/change-requests'))
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }
  async function saveStatutorySettings(event) {
    event.preventDefault(); setBusy(true); setError(''); setMessage('')
    const form = new FormData(event.currentTarget)
    try {
      const updated = await api(`/people/${selectedId}/payroll-details/statutory-settings`, { method: 'PATCH', body: {
        pfOnActualWages: form.get('pfOnActualWages') === 'on',
        esiExcluded: form.get('esiExcluded') === 'on',
        esiDisabledPerson: form.get('esiDisabledPerson') === 'on',
        esiExclusionReason: form.get('esiExclusionReason') || null,
      } })
      setDetails(updated); setMessage('Employee statutory settings saved.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }
  async function revealRequest(requestId) {
    setError('')
    try { setRevealedRequestId(requestId); setRevealed(await api(`/bank-details/change-requests/${requestId}/reveal`, { method: 'POST', body: {} })) }
    catch (failure) { setError(failure.message) }
  }
  async function reviewRequest(request, approved) {
    setError(''); setMessage('')
    try {
      await api(`/bank-details/change-requests/${request.id}`, { method: 'PATCH', body: { approved, note: '' } })
      setMessage(approved ? `Approved ${request.employeeName}’s payroll detail changes.` : `Rejected ${request.employeeName}’s payroll detail changes.`)
      setRevealed(null); setRevealedRequestId('')
      setRequests(await api('/bank-details/change-requests'))
      if (request.employeeId === selectedId) setDetails(await api(`/people/${selectedId}/payroll-details`))
    } catch (failure) { setError(failure.message) }
  }
  return <Panel title={owner ? 'Employee bank and tax details' : 'My bank and tax details'}
    description={owner ? 'Only the Company Owner can view and manage these records. Values stay masked until you explicitly reveal them.' : 'Your details are visible to you and the Company Owner. Change requests require Owner approval.'}>
    {error && <p className="feedback error" role="alert">{error}</p>}
    {message && <p className="feedback success" role="status">{message}</p>}
    {owner && <Field label="Employee"><select value={selectedId} onChange={(event) => { setSelectedId(event.target.value); setRevealed(null); setRevealedRequestId('') }}>
      {companyPeople.map((person) => <option key={person.id} value={person.id}>{person.name} · {roleNames[person.role]}</option>)}
    </select></Field>}
    {!selectedId && <p className="empty">Add a Manager or Employee first.</p>}
    {selectedId && details && <>
      <div className="panel-inset"><h3>Saved details</h3><dl className="profile-details">
        <div><dt>Account holder</dt><dd>{details.accountHolderName || 'Not provided'}</dd></div>
        <div><dt>Bank</dt><dd>{details.bankName || 'Not provided'}</dd></div>
        <div><dt>Account number</dt><dd>{details.maskedAccountNumber || 'Not provided'}</dd></div>
        <div><dt>IFSC</dt><dd>{details.maskedIfsc || 'Not provided'}</dd></div>
        <div><dt>PAN</dt><dd>{details.maskedPan || 'Not provided'}</dd></div>
        <div><dt>UAN</dt><dd>{details.maskedUan || 'Not provided'}</dd></div>
        <div><dt>ESI IP number</dt><dd>{details.maskedEsiIpNumber || 'Not provided'}</dd></div>
      </dl><button className="secondary" type="button" onClick={revealCurrent}>Reveal full details</button>
      {revealedRequestId === '' && revealed?.employeeId === selectedId && <div className="feedback"><strong>Revealed for this view</strong><p>Account: {revealed.accountNumber || '—'} · IFSC: {revealed.ifsc || '—'} · PAN: {revealed.pan || '—'} · UAN: {revealed.uan || '—'} · ESI IP: {revealed.esiIpNumber || '—'}</p></div>}</div>
      <form className="panel-form" onSubmit={submit}>
        <p className="muted">{owner ? 'Leave a field blank to keep its current value.' : 'Enter only the fields you want to add or change. Leave the others blank.'}</p>
        <div className="form-grid">
          <Field label="Account holder name" name="accountHolderName" maxLength={120} required={false} />
          <Field label="Bank name" name="bankName" maxLength={120} required={false} />
          <Field label="Account number" name="accountNumber" maxLength={100} required={false} />
          <Field label="IFSC" name="ifsc" maxLength={11} placeholder="HDFC0123456" required={false} />
          <Field label="PAN" name="pan" maxLength={10} placeholder="ABCDE1234F" required={false} />
          <Field label="UAN (optional)" name="uan" maxLength={32} required={false} />
          <Field label="ESI IP number (optional)" name="esiIpNumber" maxLength={32} required={false} />
        </div>
        <button className="primary" disabled={busy}>{busy ? 'Saving…' : owner ? 'Save details' : 'Request changes'}</button>
      </form>
      {owner && <form key={selectedId} className="panel-form" onSubmit={saveStatutorySettings}>
        <h3>Statutory contribution settings</h3>
        <label className="checkbox-line"><input type="checkbox" name="pfOnActualWages" defaultChecked={details.pfOnActualWages} /> Contribute PF on actual statutory wages instead of the configured ceiling</label>
        <label className="checkbox-line"><input type="checkbox" name="esiExcluded" defaultChecked={details.esiExcluded} /> Exclude this employee from ESI</label>
        <label className="checkbox-line"><input type="checkbox" name="esiDisabledPerson" defaultChecked={details.esiDisabledPerson} /> Employee qualifies for the configured ESI disability ceiling</label>
        <Field label="Reason for ESI exclusion"><input name="esiExclusionReason" maxLength={500} defaultValue={details.esiExclusionReason || ''} placeholder="Required when ESI is excluded" /></Field>
        {details.esiExcluded && <p className="feedback warning">ESI exclusion can lead to penalties. Confirm this employee’s coverage with your CA.</p>}
        <button className="secondary" disabled={busy}>{busy ? 'Saving…' : 'Save statutory settings'}</button>
      </form>}
    </>}
    {owner && <div className="panel-inset"><h3>Pending employee change requests</h3>
      {!requests.length && <p className="empty">No payroll detail changes are waiting for review.</p>}
      {requests.map((request) => <div className="review" key={request.id}>
        <div><h4>{request.employeeName}</h4><p>Changed: {request.changedFields.join(', ')} · Account {request.maskedAccountNumber || '—'} · IFSC {request.maskedIfsc || '—'} · PAN {request.maskedPan || '—'}</p></div>
        <button className="text-button" onClick={() => revealRequest(request.id)}>Reveal proposed values</button>
        {revealedRequestId === request.id && revealed?.employeeId === request.employeeId && <p className="feedback">Proposed account: {revealed.accountNumber || '—'} · IFSC {revealed.ifsc || '—'} · PAN {revealed.pan || '—'} · UAN {revealed.uan || '—'} · ESI IP {revealed.esiIpNumber || '—'}</p>}
        <div className="form-actions"><button className="primary" onClick={() => reviewRequest(request, true)}>Approve</button><button className="secondary" onClick={() => reviewRequest(request, false)}>Reject</button></div>
      </div>)}
    </div>}
  </Panel>
}

function EmployeeProfilePage({ profile, employeeId, refresh, showBankDetails }) {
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
    {showBankDetails && <BankDetailsPanel employeeId={employeeId} />}
  </>
}

function DocumentUpload({ employeeId, refresh, allowOfferDocuments = false }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [category, setCategory] = useState('CONTRACT')
  async function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    setBusy(true)
    setError('')
    try {
      const body = new FormData(form)
      if (!body.get('retentionUntil')) body.delete('retentionUntil')
      await api(employeeId ? `/people/${employeeId}/documents` : '/employee-documents', { method: 'POST', body })
      form.reset()
      setCategory('CONTRACT')
      refresh()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }
  return <form className="panel-form" onSubmit={submit}>
    <fieldset disabled={busy}><div className="form-grid">
      <Field label="Document type"><select name="category" value={category} onChange={(event) => setCategory(event.target.value)}>
        {Object.entries(documentLabels).filter(([value]) => allowOfferDocuments || !['OFFER_LETTER', 'OFFER_ACCEPTANCE'].includes(value))
          .map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select></Field>
      <Field label="Keep until (optional)" name="retentionUntil" type="date" required={false} />
      <Field label="File"><input name="file" type="file" accept={['OFFER_LETTER', 'OFFER_ACCEPTANCE'].includes(category) ? '.pdf' : '.pdf,.docx,.jpg,.jpeg,.png,.txt'} required /></Field>
    </div><div className="form-actions"><button className="primary">{busy ? 'Uploading…' : 'Upload document'}</button></div></fieldset>
    {error && <p className="feedback error" role="alert">{error}</p>}
  </form>
}

function DocumentDownload({ doc }) {
  return <a href={`/api/documents/${doc.id}`} aria-label={`Download ${doc.fileName}`}>
    {doc.contentType === 'application/pdf' ? 'Download PDF' : 'Download'}
  </a>
}

function DocumentsPage({ list, refresh }) {
  const currentOffer = list.find((doc) => doc.category === 'OFFER_LETTER')
  const otherDocuments = list.filter((doc) => doc.id !== currentOffer?.id)
  return <>
    <Panel title="My documents">
      {currentOffer && <div className="panel-inset offer-letter-panel">
        <OfferLetterDownload id={currentOffer.id} actionLabel="Download PDF" detail={[
          currentOffer.fileName,
          auditTime.format(new Date(currentOffer.uploadedAt)),
          currentOffer.retentionUntil && `Keep until ${formatDate(currentOffer.retentionUntil)}`,
        ].filter(Boolean).join(' · ')} />
      </div>}
      {(otherDocuments.length > 0 || !currentOffer) && <Table headings={['File', 'Type', 'Uploaded', 'Keep until', 'Download']} empty="No documents have been added."
        rows={otherDocuments.map((doc) => ({ id: doc.id, cells: [doc.fileName, documentLabels[doc.category], auditTime.format(new Date(doc.uploadedAt)), doc.retentionUntil ? formatDate(doc.retentionUntil) : '—', <DocumentDownload doc={doc} />] }))} />}
    </Panel>
    <Panel title="Add a document" description="Files are limited to 10 MB. Retention dates prevent early deletion."><DocumentUpload refresh={refresh} /></Panel>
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
    {items.map(([kind, label, title]) => <OrganizationKindPanel key={kind} kind={kind} label={label} title={title} data={data} refresh={refresh} />)}
    <OrganizationReportingTree people={data.people} />
  </>
}

function OrganizationKindPanel({ kind, label, title, data, refresh }) {
  const [editing, setEditing] = useState(null)
  const [deleteError, setDeleteError] = useState('')
  const [deletingId, setDeletingId] = useState('')
  const records = data.organization[kind] || []
  const managers = data.people.filter((person) => person.role === 'MANAGER' && person.employmentStatus !== 'OFFBOARDED')

  function fields(item = null) {
    return <div className="form-grid">
      <Field label={title} name="name" maxLength={120} defaultValue={item?.name || ''} />
      {kind === 'departments' && <Field label="Department manager"><select name="managerId" defaultValue={item?.managerId || ''}><option value="">None</option>{managers.map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}</select></Field>}
      {kind === 'locations' && <Field label="Address" name="detail" maxLength={300} required={false} defaultValue={item?.detail || ''} />}
      {kind === 'teams' && <Field label="Department"><select name="detail" defaultValue={item?.detail || ''}><option value="">None</option>{data.organization.departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select></Field>}
    </div>
  }

  async function deleteItem(item) {
    if (!window.confirm(`Delete ${label.toLowerCase()} “${item.name}”? You can only delete it when no employees or organization records depend on it.`)) return
    setDeletingId(item.id)
    setDeleteError('')
    try {
      await api(`/organization/${kind}/${item.id}`, { method: 'DELETE' })
      if (editing?.id === item.id) setEditing(null)
      await refresh()
    } catch (error) {
      setDeleteError(error.message)
    } finally {
      setDeletingId('')
    }
  }

  const baseHeadings = kind === 'locations' ? [label, 'Address'] : kind === 'teams' ? [label, 'Department'] : [label, 'Manager']
  const rows = records.map((item) => ({ id: item.id, cells: [
    item.name,
    kind === 'locations' ? item.detail || '—' : kind === 'teams'
      ? data.organization.departments.find((department) => department.id === item.detail)?.name || '—'
      : data.people.find((person) => person.id === item.managerId)?.name || '—',
    <div className="table-actions"><button type="button" className="text-button" onClick={() => { setEditing(item); setDeleteError('') }}>Edit</button>
      <button type="button" className="text-button danger" disabled={deletingId === item.id} onClick={() => deleteItem(item)}>{deletingId === item.id ? 'Deleting…' : 'Delete'}</button></div>,
  ] }))

  return <Panel title={`${label}s`} description={kind === 'teams' ? 'Teams can be connected to a department and assigned to employees.' : kind === 'departments' ? 'Assign a Manager to lead each department.' : 'Add the company locations used in employee profiles.'}>
    <ActionForm className="panel-form" button={`Add ${label.toLowerCase()}`} onSuccess={refresh}
      onSave={(body) => api(`/organization/${kind}`, { method: 'POST', body })}>
      {fields()}
    </ActionForm>
    {editing && <div className="organization-edit"><h3>Edit {label.toLowerCase()}</h3>
      <ActionForm key={editing.id} className="panel-form" button={`Save ${label.toLowerCase()}`} successMessage="Organization record updated."
        onSuccess={async () => { setEditing(null); await refresh() }}
        onSave={(body) => api(`/organization/${kind}/${editing.id}`, { method: 'PUT', body })}>
        {fields(editing)}
      </ActionForm>
      <button type="button" className="secondary" onClick={() => setEditing(null)}>Cancel edit</button>
    </div>}
    {deleteError && <p className="feedback error" role="alert">{deleteError}</p>}
    <Table headings={[...baseHeadings, 'Actions']} empty={`No ${kind} added.`} rows={rows} />
  </Panel>
}

function OrganizationReportingTree({ people }) {
  const members = people.filter((person) => ['COMPANY_ADMIN', 'MANAGER', 'EMPLOYEE'].includes(person.role)
    && person.employmentStatus !== 'OFFBOARDED')
  const peopleById = new Map(members.map((person) => [person.id, person]))
  const childrenByManager = new Map()
  for (const person of members) {
    if (!person.managerId || !peopleById.has(person.managerId)) continue
    const children = childrenByManager.get(person.managerId) || []
    children.push(person)
    childrenByManager.set(person.managerId, children)
  }
  for (const children of childrenByManager.values()) children.sort((a, b) => a.name.localeCompare(b.name))
  const roots = members.filter((person) => !person.managerId || !peopleById.has(person.managerId))
    .sort((a, b) => (a.role === 'COMPANY_ADMIN' ? -1 : b.role === 'COMPANY_ADMIN' ? 1 : a.name.localeCompare(b.name)))
  const seen = new Set()

  function renderNode(person) {
    if (seen.has(person.id)) return null
    seen.add(person.id)
    const children = childrenByManager.get(person.id) || []
    return <li key={person.id}>
      <div className="organization-tree-node"><span className="organization-tree-avatar">{Array.from(person.name || '?')[0].toUpperCase()}</span>
        <span className="organization-tree-person"><strong>{person.name}</strong><small>{roleNames[person.role]}{person.jobTitle ? ` · ${person.jobTitle}` : ''}</small></span>
        <span className="organization-tree-count">{children.length} direct report{children.length === 1 ? '' : 's'}</span>
      </div>
      {children.length > 0 && <ul>{children.map(renderNode)}</ul>}
    </li>
  }

  return <Panel title="Reporting structure" description="A company tree showing each Manager and Employee under their reporting manager.">
    {roots.length ? <ul className="organization-tree">{roots.map(renderNode)}</ul> : <p className="empty">Add Managers or Employees to see the reporting structure.</p>}
  </Panel>
}

function companyTimezoneForCountry(country) {
  const normalized = (country || '').trim().toLocaleLowerCase()
  return ['india', 'republic of india', 'in'].includes(normalized) ? 'Asia/Kolkata' : ''
}

function CompanyProfileForm({ profile, refresh }) {
  const [country, setCountry] = useState(profile.country || '')
  const [timezone, setTimezone] = useState(() => companyTimezoneForCountry(profile.country) || profile.timezone || '')
  useEffect(() => {
    setCountry(profile.country || '')
    setTimezone(companyTimezoneForCountry(profile.country) || profile.timezone || '')
  }, [profile.country, profile.timezone])

  function updateCountry(value) {
    const suggestedTimezone = companyTimezoneForCountry(value)
    setCountry(value)
    if (suggestedTimezone) setTimezone(suggestedTimezone)
    else if (companyTimezoneForCountry(country)) setTimezone('')
  }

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
        <Field label="Country"><input name="country" maxLength={100} value={country} onChange={(event) => updateCountry(event.target.value)} placeholder="e.g. India" autoComplete="country-name" required /></Field>
        <Field label="Time zone"><input name="timezone" maxLength={80} value={timezone} onChange={(event) => setTimezone(event.target.value)} placeholder="e.g. Asia/Kolkata" required /></Field>
        <Field label="Industry" name="industry" maxLength={120} defaultValue={profile.industry || ''} required={false} placeholder="e.g. Financial services" />
        <Field label="Company size"><select name="companySize" defaultValue={profile.companySize || ''}><option value="">Choose later</option>{['1-10','11-50','51-200','201-500','501-1000','1000+'].map((size) => <option key={size} value={size}>{size} employees</option>)}</select></Field>
        <Field label="Website" name="website" type="url" maxLength={254} defaultValue={profile.website || ''} required={false} placeholder="https://example.com" autoComplete="url" />
        <Field label="Company logo"><input type="file" name="logo" accept="image/png,image/jpeg,image/webp" /></Field>
      </div>
      <p className="muted setup-note">India automatically uses Asia/Kolkata. For another country, enter its IANA time zone; this field does not use your device’s time zone.</p>
      <Field label="Business address"><textarea name="businessAddress" maxLength={500} rows={3} defaultValue={profile.businessAddress || ''} /></Field>
      <p className="muted setup-note">PNG, JPG, or WebP · Up to 5 MB · Optional now, editable later</p>
    </ActionForm>
  </Panel>
}

function CompanySetup({ user, onComplete, onSignOut }) {
  const [step, setStepState] = useState(0)
  const [profile, setProfile] = useState(null)
  const [organization, setOrganization] = useState(null)
  const [people, setPeople] = useState([])
  const [payrollSettings, setPayrollSettings] = useState(null)
  const [leaveTypes, setLeaveTypes] = useState([])
  const [leavePolicies, setLeavePolicies] = useState([])
  const [role, setRole] = useState('MANAGER')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  const [teamSetupUrl, setTeamSetupUrl] = useState('')
  const [teamOfferLetterDocumentId, setTeamOfferLetterDocumentId] = useState(null)
  const [teamEmployeeSetupPending, setTeamEmployeeSetupPending] = useState(false)
  const managers = people.filter((person) => person.role === 'MANAGER' && person.employmentStatus === 'ACTIVE')

  function setStep(nextStep) {
    setStepState(nextStep)
    api('/company-setup/progress', { method: 'PATCH', body: { step: nextStep } })
      .catch((failure) => setError(`Your progress could not be saved: ${failure.message}`))
  }

  async function loadSetup() {
    const [company, org, members, types, policies, payroll] = await Promise.all([
      api('/company-profile'), api('/organization'), api('/people'), api('/leave-types'), api('/leave-policies'), api('/payroll/settings'),
    ])
    setProfile(company)
    setStepState(company.setupStep || 0)
    setOrganization(org)
    setPeople(members)
    setLeaveTypes(types)
    setLeavePolicies(policies)
    setPayrollSettings(payroll)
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

  const steps = ['Company profile', 'Organization', 'Team members', 'Leave settings', 'Review setup']
  return <main className="setup-shell">
    <header className="setup-header"><Brand /><button className="secondary" onClick={onSignOut}>Sign out</button></header>
    <section className="setup-intro"><span className="eyebrow">WELCOME TO WORKHARBOR</span><h1>Set up {profile.companyName}</h1>
      <p>Let’s get your company workspace ready. You can change these details later.</p></section>
    <nav className="setup-progress" aria-label="Company setup steps">{steps.map((label, index) => <button type="button" key={label} onClick={() => index <= step && setStep(index)} aria-current={step === index ? 'step' : undefined} disabled={index > step}>
      <span>{index < step ? '✓' : index + 1}</span>{label}
    </button>)}</nav>
    {error && <p className="feedback error" role="alert">{error}</p>}

    {step === 0 && <>
      <div className="setup-step-heading"><span>01 / 05 · Required</span><h2>Tell us about your company</h2><p>Country and time zone are needed for dates and local workflows. Other details are optional.</p></div>
      <CompanyProfileForm profile={profile} refresh={() => loadSetup().catch((failure) => setError(failure.message))} />
      <div className="setup-actions"><span className="muted">Save your country and time zone to continue. Payroll legal details will be collected in Payroll setup later.</span><button className="primary" disabled={!profile.country || !profile.timezone} onClick={() => setStep(1)}>Continue →</button></div>
    </>}

    {step === 1 && <>
      <div className="setup-step-heading"><span>02 / 05 · Optional</span><h2>Set up your organization</h2><p>Add departments, locations, and teams now, or skip and finish later from Organization.</p></div>
      <OrganizationPage data={{ organization, people }} showProfile={false} refresh={() => loadSetup().catch((failure) => setError(failure.message))} />
      <div className="setup-actions"><button className="secondary" onClick={() => setStep(0)}>← Back</button><span /><div><button className="text-button" onClick={() => setStep(2)}>Skip for now</button><button className="primary" onClick={() => setStep(2)}>Continue →</button></div></div>
    </>}

    {step === 2 && <>
      <div className="setup-step-heading"><span>03 / 05 · Optional</span><h2>Build your team</h2><p>Add Managers and Employees from the same form, including a starting monthly salary. If no Manager exists yet, the Company Owner can temporarily receive employee approvals. You can skip this and add people later.</p></div>
      <Panel title="Add a team member" description="Choose their role, start date, organization details, and starting salary. WorkHarbor creates the salary revision and offer letter PDF. Employee setup links are generated after acceptance; Manager links are ready to share. No email is sent during development.">
        <ActionForm className="panel-form" button={role === 'MANAGER' ? 'Add manager' : 'Add employee'} onSuccess={(result) => { setTeamSetupUrl(result.setupUrl || ''); setTeamOfferLetterDocumentId(result.offerLetterDocumentId || null); setTeamEmployeeSetupPending(role === 'EMPLOYEE' && !result.setupUrl); setRole('MANAGER'); loadSetup().catch((failure) => setError(failure.message)) }}
          onSave={(body) => api('/people', { method: 'POST', body: { ...body, startDate: body.startDate || null,
            monthlySalary: Number(body.monthlySalary), salaryCurrency: payrollSettings?.currency || 'INR' } })}>
          <div className="form-grid">
            <Field label="Full name" name="name" maxLength={120} />
            <Field label="Work email" name="email" type="email" maxLength={254} />
            <Field label="Assign role"><select name="role" value={role} onChange={(event) => setRole(event.target.value)}><option value="MANAGER">Manager</option><option value="EMPLOYEE">Employee</option></select></Field>
            <Field label="Planned start date" name="startDate" type="date" defaultValue={localToday()} />
            <Field label={`Starting monthly salary (${payrollSettings?.currency || 'INR'})`} name="monthlySalary" type="number" min="0.01" step="0.01" required placeholder="e.g. 35000.00" />
            {role === 'EMPLOYEE' && <>
              <Field label="Reporting manager"><select name="managerId" defaultValue={managers.length ? '' : user.id} required>
                {managers.length ? <option value="" disabled>Choose a manager</option> : null}
                {managers.map((manager) => <option key={manager.id} value={manager.id}>{manager.name}</option>)}
                {!managers.length && <option value={user.id}>{user.name} (temporary approver)</option>}
              </select></Field>
              <Field label="Job title" name="jobTitle" maxLength={120} placeholder="e.g. Payroll specialist" />
              <Field label="Department" name="department" maxLength={120} placeholder="e.g. Finance" />
              <Field label="Department assignment"><select name="departmentId" defaultValue=""><option value="">Choose later</option>{organization.departments.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
              <Field label="Team assignment"><select name="teamId" defaultValue=""><option value="">Choose later</option>{organization.teams.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
              <Field label="Location assignment"><select name="locationId" defaultValue=""><option value="">Choose later</option>{organization.locations.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></Field>
            </>}
          </div>
          <p className="setup-note">Starting pay is saved as the person’s first effective-dated salary revision. WorkHarbor uses the company payroll currency; later salary changes are recorded separately.</p>
          <p className="setup-note">{roleAccess[role]}</p>
          {role === 'EMPLOYEE' && !managers.length && <p className="setup-note">You can add the employee now. The Company Owner will temporarily receive approvals; assign a Manager from People later.</p>}
        </ActionForm>
        {teamSetupUrl && <SetupLinkCard url={teamSetupUrl} offerLetterDocumentId={teamOfferLetterDocumentId} />}
        {teamEmployeeSetupPending && !teamOfferLetterDocumentId && <p className="feedback success" role="status">The Employee’s account setup link will be available after the Company Owner adds salary, issues the offer letter, and records acceptance from the employee record.</p>}
        <Table headings={['Name','Email','Role','Reports to','Status']} empty="No additional team members added yet. The Company Owner account is ready."
          rows={people.filter((person) => ['MANAGER','EMPLOYEE'].includes(person.role)).map((person) => ({ id: person.id, cells: [person.name,person.email,roleNames[person.role],person.managerName || '—',person.employmentStatus.replace('_',' ')] }))} />
      </Panel>
      <div className="setup-actions"><button className="secondary" onClick={() => setStep(1)}>← Back</button><span /><div><button className="text-button" onClick={() => setStep(3)}>Skip for now</button><button className="primary" onClick={() => setStep(3)}>Continue →</button></div></div>
    </>}

    {step === 3 && <>
      <div className="setup-step-heading"><span>04 / 05 · Optional</span><h2>Set up leave policies</h2><p>Choose allowances and accrual now, or skip and configure these later from Leave policies.</p></div>
      <LeavePoliciesPage policies={leavePolicies} types={leaveTypes} refresh={() => loadSetup().catch((failure) => setError(failure.message))} />
      <div className="setup-actions"><button className="secondary" onClick={() => setStep(2)}>← Back</button><span /><div><button className="text-button" onClick={() => setStep(4)}>Skip for now</button><button className="primary" onClick={() => setStep(4)}>Review setup →</button></div></div>
    </>}

    {step === 4 && <>
      <div className="setup-step-heading"><span>05 / 05 · Review</span><h2>Review before finishing</h2><p>Check what is ready. You can complete optional setup later from your company workspace.</p></div>
      <Panel title="Setup checklist">
        <Table headings={['Step','Status','Details']} empty="" rows={[
          { id: 'profile', cells: ['Company profile', profile.country && profile.timezone ? 'Ready' : 'Required', `${profile.companyName} · ${profile.country || 'Country missing'} · ${profile.timezone || 'Time zone missing'} · Logo ${profile.hasLogo ? 'added' : 'not added'}`] },
          { id: 'organization', cells: ['Organization', organization.departments.length || organization.teams.length || organization.locations.length ? 'Started' : 'Can finish later', `${organization.departments.length} departments · ${organization.teams.length} teams · ${organization.locations.length} locations`] },
          { id: 'team', cells: ['Team members', people.some((person) => ['MANAGER','EMPLOYEE'].includes(person.role)) ? 'Started' : 'Can finish later', `${people.filter((person) => ['MANAGER','EMPLOYEE'].includes(person.role)).length} Managers and Employees added. The guided form records each person’s starting monthly salary.`] },
          { id: 'leave', cells: ['Leave policies', leavePolicies.length ? 'Started' : 'Can finish later', `${leavePolicies.length} policies configured`] },
          { id: 'payroll', cells: ['Payroll setup', 'Partly ready', `Starting salary is captured with each person added here in ${payrollSettings?.currency || 'INR'}. Legal company name and tax identifiers can be completed later in Payroll settings.`] },
        ]} />
      </Panel>
      <div className="setup-actions"><button className="secondary" onClick={() => setStep(3)}>← Back</button><span /><button className="primary" disabled={saving || !profile.country || !profile.timezone} onClick={finish}>{saving ? 'Finishing…' : 'Confirm and finish setup'}</button></div>
    </>}
  </main>
}

function LeavePoliciesPage({ policies, types, balanceSettings, refresh }) {
  const insufficientBalanceAction = balanceSettings?.insufficientBalanceAction || 'ASK_MANAGER'
  return <>
    <Panel title="When a request exceeds the leave balance" description="By default, send it to the Manager to resolve. WorkHarbor never converts the extra days to unpaid leave automatically.">
      <ActionForm className="panel-form" button="Save balance handling" onSuccess={refresh}
        onSave={(body) => api('/leave-policies/settings', { method: 'PUT', body })}>
        <Field label="Insufficient balance action"><select name="insufficientBalanceAction" defaultValue={insufficientBalanceAction}>
          <option value="ASK_MANAGER">Send to Manager for review (default)</option>
          <option value="BLOCK">Block submission until the balance issue is resolved</option>
        </select></Field>
      </ActionForm>
    </Panel>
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
  const [error, setError] = useState('')
  async function cancel(id) {
    setError('')
    try { await api(`/leave/${id}/cancel`, { method: 'POST', body: {} }); refresh() }
    catch (failure) { setError(failure.message) }
  }
  return <>
    {user.employmentStatus === 'ACTIVE' ? <Panel title="Request leave" description={`Your request will be sent to ${user.managerName}. Once approved, working-day attendance is created automatically; Sundays and company holidays are skipped.`}>
      <ActionForm className="panel-form" button="Submit request" onSuccess={refresh}
        onSave={(body) => api('/leave', { method: 'POST', body })}>
        <div className="form-grid three">
          <Field label="Leave type"><select name="type">{types.map((type) => <option key={type.id} value={type.id}>{type.name} · {type.paid ? 'Paid' : 'Unpaid'}</option>)}</select></Field>
          <Field label="Start date" name="start" type="date" defaultValue={requestedDate} />
          <Field label="End date" name="end" type="date" defaultValue={requestedDate} />
        </div>
      </ActionForm>
    </Panel> : <Panel title="Leave requests unavailable" description="Leave requests are available while your employment status is active." />}
    {error && <p className="feedback error" role="alert">{error}</p>}
    <Panel title="Request history"><LeaveTable list={list} onCancel={cancel} /></Panel>
  </>
}

function Reviews({ list, refresh }) {
  const pending = list.filter((item) => item.status === 'PENDING')
  return <>
    <Panel title="Pending requests">
      {!pending.length && <p className="empty">You’re up to date. No requests need your decision.</p>}
      {pending.map((item) => <div className="review" key={item.id}>
        <div><h3>{item.employeeName}</h3><p>{item.typeName} · {item.paid ? 'Paid' : 'Unpaid'} · {dateRange(item)}</p></div>
        {item.insufficientBalance && <p className="feedback warning" role="status">This request exceeds the employee’s current paid leave balance. Resolve it before approval; WorkHarbor will not automatically convert the extra days to unpaid leave.</p>}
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

function Page({ page, user, navigate, onSignOut, requestedDate, onRequest, personalView = false, canRequestLeave = false, requestedPayslip }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const refresh = () => setRevision((value) => value + 1)

  useEffect(() => {
    let active = true
    const overviewRequests = personalView
      ? [['holidays', '/holidays'], ['balances', '/employee-balances'], ['onboardingTasks', '/onboarding/my-tasks'],
        ...(canRequestLeave ? [['leave', '/leave']] : [])]
      : user.role === 'COMPANY_ADMIN'
      ? [['people', '/people'], ['holidays', '/holidays'], ['reviews', '/reviews'], ['audit', '/audit'], ['onboardingTasks', '/onboarding/my-tasks'],
        ['companyProfile', '/company-profile'], ['organization', '/organization'], ['policies', '/leave-policies'], ['invitations', '/invitations']]
      : user.role === 'MANAGER'
        ? [['people', '/people'], ['reviews', '/reviews'], ['onboardingTasks', '/onboarding/my-tasks']]
        : [['companies', '/companies']]
    const requests = page === 'overview' ? overviewRequests
      : page === 'account' ? []
      : page === 'leave' ? [['leave', pagePaths.leave], ['me', pagePaths.me], ['leave-types', pagePaths['leave-types']]]
      : page === 'holidays' && canRequestLeave ? [['holidays', pagePaths.holidays], ['leave', pagePaths.leave]]
      : page === 'organization' ? [['organization', pagePaths.organization], ['people', pagePaths.people], ['companyProfile', '/company-profile']]
      : page === 'people' && user.role === 'COMPANY_ADMIN' ? [['people', pagePaths.people], ['organization', '/organization'], ['invitations', '/invitations']]
      : page === 'recruitment' ? [['recruitment', pagePaths.recruitment], ['people', pagePaths.people],
        ['organization', pagePaths.organization], ['payrollSettings', '/payroll/settings']]
      : page === 'leave-policies' ? [['policies', pagePaths['leave-policies']], ['leave-types', pagePaths['leave-types']], ['balanceSettings', '/leave-policies/settings']]
      : page === 'security' ? [['sessions', pagePaths.security]]
      : page === 'onboarding' ? [['templates', pagePaths.onboarding], ['organization', '/organization']]
      : page === 'growth' ? [['goals', pagePaths['employee-goals']], ['reviews', pagePaths['employee-reviews']],
        ['development', pagePaths['employee-development']], ['history', pagePaths['employment-history']]]
      : page === 'attendance' ? [['attendance', `/attendance?year=${new Date().getFullYear()}&month=${new Date().getMonth() + 1}&selfOnly=${personalView}`],
        ...(!personalView && user.role === 'COMPANY_ADMIN' ? [['weeklyOffSettings', '/attendance/settings']] : []),
        ...(!personalView ? [['people', '/people']] : [])]
      : page === 'payroll' ? [['settings', '/payroll/settings'], ['runs', '/payroll/runs'], ['people', '/people'],
        ['settlements', '/payroll/settlements'], ['leaveEncashment', '/payroll/leave-encashment'], ['gratuityConfig', '/payroll/gratuity/config'],
        ['advances', '/payroll/advances'], ['bonuses', '/payroll/bonuses'], ['minimumWages', '/payroll/minimum-wages']]
      : page === 'payslips' ? [['payslips', '/payroll/my-payslips'], ['settlements', '/payroll/my-settlements']]
      : [[page, pagePaths[page]]]
    Promise.all(requests.map(async ([key, path]) => [key, await api(path)]))
      .then((values) => { if (active) { setData(Object.fromEntries(values)); setError('') } })
      .catch((failure) => {
        if (!active) return
        if (failure.status === 401) onSignOut()
        else setError(failure.message)
      })
    return () => { active = false }
  }, [page, user.role, personalView, canRequestLeave, revision, onSignOut])

  if (error) return <div role="alert" className="panel-inset"><p>{error}</p><button className="secondary" onClick={refresh}>Try again</button></div>
  if (!data) return <p role="status" className="muted">Loading…</p>

  switch (page) {
    case 'overview': return <Overview user={user} data={data} navigate={navigate} onRequest={onRequest} refresh={refresh}
      personalView={personalView} canRequestLeave={canRequestLeave} />
    case 'holidays': return <Holidays list={data.holidays} leave={data.leave} editable={!personalView && user.role === 'COMPANY_ADMIN'}
      canRequest={canRequestLeave && user.employmentStatus === 'ACTIVE'}
      refresh={refresh} onRequest={onRequest} />
    case 'leave-types': return <LeaveTypes list={data['leave-types']} refresh={refresh} />
    case 'people': return <People list={data.people} organization={data.organization} invitations={data.invitations}
      refresh={refresh} managerMode={user.role === 'MANAGER'} currentUser={user} />
    case 'recruitment': return <RecruitmentPage candidates={data.recruitment} people={data.people}
      departments={data.organization.departments} salaryCurrency={data.payrollSettings.currency}
      refresh={refresh} openPeople={() => navigate('people')} />
    case 'profile': return <EmployeeProfilePage profile={data.profile} employeeId={user.id} refresh={refresh}
      showBankDetails={user.role !== 'COMPANY_ADMIN'} />
    case 'documents': return <DocumentsPage list={data.documents} refresh={refresh} />
    case 'balances': return <BalancesPage list={data.balances} />
    case 'growth': return <GrowthPage goals={data.goals} reviews={data.reviews} development={data.development} history={data.history} refresh={refresh} />
    case 'organization': return <OrganizationPage data={{ ...data, companyProfile: data.companyProfile }} refresh={refresh} />
    case 'leave-policies': return <LeavePoliciesPage policies={data.policies} types={data['leave-types']} balanceSettings={data.balanceSettings} refresh={refresh} />
    case 'leave': return <MyLeave user={data.me} list={data.leave} types={data['leave-types']} refresh={refresh} requestedDate={requestedDate} />
    case 'audit': return <Panel title="Company audit log" description="Showing the latest 100 administrative events.">
      <Table headings={['When', 'Performed by', 'Action', 'Record', 'Details']} empty="No events have been recorded yet."
        rows={data.audit.map((event) => ({ id: event.id, cells: [
          auditTime.format(new Date(event.createdAt)), event.actorName, auditActions[event.action] || event.action, event.targetLabel, event.details || '—',
        ] }))} />
    </Panel>
    case 'security': return <SecuritySessions list={data.sessions} currentAccountId={user.id} refresh={refresh} />
    case 'onboarding': return <OnboardingTemplatesPage templates={data.templates} departments={data.organization.departments} refresh={refresh} />
    case 'reviews': return <Reviews list={data.reviews} refresh={refresh} />
    case 'attendance': return <AttendancePage records={data.attendance} people={data.people || []} user={user}
      personalView={personalView} weeklyOffSettings={data.weeklyOffSettings} refresh={refresh} />
    case 'payroll': return <PayrollPage settings={data.settings} runs={data.runs} people={data.people} user={user}
      settlements={data.settlements} leaveEncashment={data.leaveEncashment} gratuityConfig={data.gratuityConfig}
      advances={data.advances} bonuses={data.bonuses} minimumWages={data.minimumWages} refresh={refresh} navigate={navigate} />
    case 'payslips': return <PayslipsPage slips={data.payslips} settlements={data.settlements || []} requestedPayslip={requestedPayslip} />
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

function AttendancePage({ records, people, user, weeklyOffSettings, refresh, personalView }) {
  const [error, setError] = useState('')
  const [weeklyOffDays, setWeeklyOffDays] = useState(weeklyOffSettings?.weeklyOffDays || ['SUNDAY'])
  const [scheduleMessage, setScheduleMessage] = useState('')
  const today = new Date()
  const [year, setYear] = useState(today.getFullYear())
  const [month, setMonth] = useState(today.getMonth() + 1)
  const [monthState, setMonthState] = useState({ status: 'OPEN' })
  const [monthRecords, setMonthRecords] = useState(records)
  const [history, setHistory] = useState([])
  const [teamReadiness, setTeamReadiness] = useState(null)
  const [batchDate, setBatchDate] = useState(localToday())
  const [batchRows, setBatchRows] = useState({})
  const [batchMessage, setBatchMessage] = useState('')
  const canManage = !personalView && ['COMPANY_ADMIN', 'MANAGER'].includes(user.role)
  const owner = canManage && user.role === 'COMPANY_ADMIN'
  const locked = monthState.status === 'LOCKED'
  const monthQuery = `year=${year}&month=${month}`
  useEffect(() => { if (weeklyOffSettings) setWeeklyOffDays(weeklyOffSettings.weeklyOffDays) }, [weeklyOffSettings])
  useEffect(() => {
    let active = true
    Promise.all([
      api(`/attendance?${monthQuery}&selfOnly=${personalView}`), api(`/attendance/month?${monthQuery}`),
      api(`/attendance/history?${monthQuery}&selfOnly=${personalView}`),
      canManage ? api(`/attendance/readiness?${monthQuery}`) : Promise.resolve(null),
    ]).then(([rows, state, changes, readiness]) => {
      if (active) { setMonthRecords(rows); setMonthState(state); setHistory(changes); setTeamReadiness(readiness); setError('') }
    }).catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [monthQuery, records, canManage, personalView])
  const batchPeople = people.filter((person) => ['MANAGER', 'EMPLOYEE'].includes(person.role)
    && ['ACTIVE', 'ON_LEAVE'].includes(person.employmentStatus))
  useEffect(() => {
    const existing = new Map(monthRecords.filter((record) => record.workDate === batchDate)
      .map((record) => [record.employeeId, record]))
    setBatchRows(Object.fromEntries(batchPeople.map((person) => {
      const record = existing.get(person.id)
      return [person.id, { status: record?.status || '', checkIn: record?.checkIn || '', checkOut: record?.checkOut || '', note: record?.note || '' }]
    })))
  }, [batchDate, monthRecords, people])
  async function save(event) {
    event.preventDefault()
    const form = event.currentTarget
    const values = Object.fromEntries(new FormData(form))
    const employeeId = values.employeeId
    delete values.employeeId
    if (!values.checkIn) values.checkIn = null
    if (!values.checkOut) values.checkOut = null
    setError('')
    try {
      await api(employeeId ? `/people/${employeeId}/attendance` : '/attendance/my', { method: 'PUT', body: values })
      form.reset()
      refresh()
    } catch (failure) { setError(failure.message) }
  }
  async function saveDailyAttendance(event) {
    event.preventDefault()
    setError(''); setBatchMessage('')
    const entries = batchPeople.filter((person) => batchRows[person.id]?.status)
      .map((person) => ({ employeeId: person.id, ...batchRows[person.id],
        checkIn: batchRows[person.id].checkIn || null, checkOut: batchRows[person.id].checkOut || null,
        note: batchRows[person.id].note || null }))
    if (!entries.length) { setError('Choose an attendance status for at least one team member.'); return }
    try {
      const saved = await api('/attendance/batch', { method: 'POST', body: { workDate: batchDate, records: entries } })
      setBatchMessage(`Saved attendance for ${saved.length} team member(s).`)
      refresh()
    } catch (failure) { setError(failure.message) }
  }
  async function confirmTeam() {
    try { await api(`/attendance/confirm?${monthQuery}`, { method: 'POST', body: {} }); setError(''); refresh() }
    catch (failure) { setError(failure.message) }
  }
  async function reopen(event) {
    event.preventDefault()
    const form = event.currentTarget
    const reason = new FormData(form).get('reason')
    try { await api(`/attendance/reopen?${monthQuery}`, { method: 'POST', body: { reason } }); form.reset(); setError(''); refresh() }
    catch (failure) { setError(failure.message) }
  }
  async function saveWeeklyOffDays(event) {
    event.preventDefault()
    setScheduleMessage('')
    try {
      const result = await api('/attendance/settings', { method: 'PUT', body: { weeklyOffDays } })
      setWeeklyOffDays(result.weeklyOffDays)
      setScheduleMessage('Weekly off days saved. Leave attendance and loss-of-pay will use this schedule for new calculations.')
      refresh()
    } catch (failure) { setScheduleMessage(failure.message) }
  }
  const monthStart = `${year}-${String(month).padStart(2, '0')}-01`
  const monthEnd = `${year}-${String(month).padStart(2, '0')}-${String(new Date(year, month, 0).getDate()).padStart(2, '0')}`
  const maxMonth = year === today.getFullYear() && month === today.getMonth() + 1 ? localToday() : monthEnd
  useEffect(() => {
    setBatchDate(year === today.getFullYear() && month === today.getMonth() + 1 ? localToday() : monthStart)
  }, [year, month])
  const monthTitle = new Date(year, month - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' })
  return <>
    <Panel title={`${monthTitle} attendance`} description="Keep each month open while attendance is being entered and confirmed. A payroll draft locks the month.">
      <div className="inline-form attendance-period"><Field label="Month"><select value={month} onChange={(event) => setMonth(Number(event.target.value))}>{Array.from({ length: 12 }, (_, index) => index + 1).filter((value) => year < today.getFullYear() || value <= today.getMonth() + 1).map((value) => <option key={value} value={value}>{new Date(2020, value - 1).toLocaleString(undefined, { month: 'long' })}</option>)}</select></Field><Field label="Year"><select value={year} onChange={(event) => { const nextYear = Number(event.target.value); setYear(nextYear); if (nextYear === today.getFullYear()) setMonth((value) => Math.min(value, today.getMonth() + 1)) }}>{[today.getFullYear() - 2, today.getFullYear() - 1, today.getFullYear()].map((value) => <option key={value} value={value}>{value}</option>)}</select></Field><span className={`status ${monthState.status.toLowerCase()}`}>{statusLabel(monthState.status)}</span>{canManage && !locked && <button className="secondary" onClick={confirmTeam}>{user.role === 'MANAGER' ? 'Confirm team attendance' : 'Confirm company attendance'}</button>}</div>
      {locked && <p className="feedback warning" role="status">This month is locked because a payroll draft exists. No attendance edits are allowed.</p>}
      {monthState.status === 'CONFIRMED' && !locked && <p className="feedback success" role="status">Attendance confirmed by {monthState.confirmedBy || 'the approver'}{monthState.confirmedAt ? ` · ${auditTime.format(new Date(monthState.confirmedAt))}` : ''}.</p>}
      {owner && locked && <form className="panel-form reopen-form" onSubmit={reopen}><Field label="Reason to reopen attendance"><input name="reason" maxLength="500" required placeholder="Explain the correction needed" /></Field><button className="secondary" type="submit">Reopen month</button></form>}
      {error && <p className="feedback error" role="alert">{error}</p>}
      {canManage && teamReadiness?.unconfirmed?.length > 0 && <div className="panel-inset"><h3>{user.role === 'MANAGER' ? 'Team attendance to review' : 'Company attendance to review'}</h3><Table headings={['Employee','Reporting manager','Issue']} empty="Everyone has attendance recorded and confirmed." rows={teamReadiness.unconfirmed.map((person) => ({ id: person.employeeId, cells: [person.employeeName, person.managerName || '—', person.reason] }))} /></div>}
      {canManage && <form className="panel-form daily-attendance-form" onSubmit={saveDailyAttendance}>
        <h3>Record a day for your team</h3>
        <p className="muted">Choose a status for the people you’re recording. Blank rows are skipped. Managers can update only their direct reports.</p>
        <Field label="Work date"><input type="date" value={batchDate} min={monthStart} max={maxMonth} required onChange={(event) => setBatchDate(event.target.value)} /></Field>
        <div className="table-scroll"><table><thead><tr><th>Team member</th><th>Status</th><th>Check-in</th><th>Check-out</th><th>Note</th></tr></thead>
          <tbody>{batchPeople.map((person) => { const row = batchRows[person.id] || {}; return <tr key={person.id}>
            <td>{person.name}<small className="muted">{roleNames[person.role]}</small></td>
            <td><select aria-label={`${person.name} attendance status`} value={row.status || ''} onChange={(event) => setBatchRows((current) => ({ ...current, [person.id]: { ...current[person.id], status: event.target.value } }))}>
              <option value="">Skip this person</option><option value="PRESENT">Present</option><option value="ABSENT">Absent</option><option value="HALF_DAY">Half day</option><option value="ON_PAID_LEAVE">On paid leave</option><option value="ON_UNPAID_LEAVE">On unpaid leave</option><option value="HOLIDAY">Holiday</option><option value="WEEKLY_OFF">Weekly off</option>
            </select></td>
            <td><input aria-label={`${person.name} check-in`} type="time" value={row.checkIn || ''} disabled={row.status !== 'PRESENT'} onChange={(event) => setBatchRows((current) => ({ ...current, [person.id]: { ...current[person.id], checkIn: event.target.value } }))} /></td>
            <td><input aria-label={`${person.name} check-out`} type="time" value={row.checkOut || ''} disabled={row.status !== 'PRESENT'} onChange={(event) => setBatchRows((current) => ({ ...current, [person.id]: { ...current[person.id], checkOut: event.target.value } }))} /></td>
            <td><input aria-label={`${person.name} attendance note`} maxLength="500" value={row.note || ''} onChange={(event) => setBatchRows((current) => ({ ...current, [person.id]: { ...current[person.id], note: event.target.value } }))} /></td>
          </tr> })}</tbody></table></div>
        {batchMessage && <p className="feedback success" role="status">{batchMessage}</p>}
        <button className="primary" type="submit" disabled={locked || batchPeople.length === 0}>Save daily attendance</button>
      </form>}
      <form className="panel-form" onSubmit={save}><div className="form-grid">
        <Field label="Work date"><input name="workDate" type="date" min={monthStart} max={maxMonth} defaultValue={month === today.getMonth() + 1 && year === today.getFullYear() ? localToday() : monthStart} required /></Field>
        {canManage && <Field label="Team member"><select name="employeeId" defaultValue=""><option value="">My own record</option>{people.map((person) => <option key={person.id} value={person.id}>{person.name} · {roleNames[person.role]}</option>)}</select></Field>}
        <Field label="Status"><select name="status" defaultValue="PRESENT"><option value="PRESENT">Present</option><option value="ABSENT">Absent</option><option value="HALF_DAY">Half day</option><option value="ON_PAID_LEAVE">On paid leave</option><option value="ON_UNPAID_LEAVE">On unpaid leave</option><option value="HOLIDAY">Holiday</option><option value="WEEKLY_OFF">Weekly off</option></select></Field>
        <Field label="Check-in (optional)"><input name="checkIn" type="time" /></Field>
        <Field label="Check-out (optional)"><input name="checkOut" type="time" /></Field>
        <Field label="Note (optional)"><input name="note" maxLength="500" /></Field>
      </div><button className="primary" type="submit" disabled={locked || (!canManage && monthState.status !== 'OPEN')}>Save attendance</button></form>
    </Panel>
    <Panel title={canManage ? 'Attendance records' : 'My attendance'} description="Absent and unpaid-leave days count toward loss of pay; half days count as half a day. Attendance history is retained for review.">
      <Table headings={['Date','Team member','Status','Source','Confirmation','Check-in','Check-out','Note']} empty="No attendance has been recorded for this month."
        rows={monthRecords.map((item) => ({ id: item.id, cells: [formatDate(item.workDate), item.employeeName, attendanceLabel(item.status), attendanceLabel(item.source || 'OWNER'), item.confirmedAt ? `Confirmed by ${item.confirmedBy || 'approver'} · ${auditTime.format(new Date(item.confirmedAt))}` : 'Unconfirmed', item.checkIn || '—', item.checkOut || '—', item.note || '—'] }))} />
    </Panel>
    {owner && <Panel title="Weekly off days" description="Choose any combination. New companies default to Sunday only. These days are skipped when approved leave creates attendance and when loss-of-pay days are calculated.">
      <form className="panel-form" onSubmit={saveWeeklyOffDays}>
        <div className="weekly-off-days">{[
          ['MONDAY', 'Monday'], ['TUESDAY', 'Tuesday'], ['WEDNESDAY', 'Wednesday'], ['THURSDAY', 'Thursday'],
          ['FRIDAY', 'Friday'], ['SATURDAY', 'Saturday'], ['SUNDAY', 'Sunday'],
        ].map(([value, label]) => <label className="checkbox-line" key={value}><input type="checkbox" checked={weeklyOffDays.includes(value)}
          onChange={(event) => setWeeklyOffDays((current) => event.target.checked ? [...current, value] : current.filter((day) => day !== value))} />{label}</label>)}</div>
        {scheduleMessage && <p className="feedback" role="status">{scheduleMessage}</p>}
        <button className="primary" type="submit">Save weekly schedule</button>
      </form>
    </Panel>}
    <Panel title="Attendance edit history" description="Shows old and new values, who made each change, and when it was made.">
      <Table headings={['When','Employee','Date','Old status','New status','Old times','New times','Old note','New note','Old source','New source','Old confirmation','New confirmation','Edited by']} empty="No attendance edits have been recorded for this month."
        rows={history.map((item) => ({ id: item.id, cells: [auditTime.format(new Date(item.editedAt)), item.employeeName, formatDate(item.workDate), attendanceLabel(item.oldStatus || 'NEW'), attendanceLabel(item.newStatus), `${item.oldCheckIn || '—'}–${item.oldCheckOut || '—'}`, `${item.newCheckIn || '—'}–${item.newCheckOut || '—'}`, item.oldNote || '—', item.newNote || '—', item.oldSource ? attendanceLabel(item.oldSource) : '—', attendanceLabel(item.newSource), item.oldConfirmedBy ? `${item.oldConfirmedBy} · ${item.oldConfirmedAt ? auditTime.format(new Date(item.oldConfirmedAt)) : 'time unavailable'}` : '—', item.newConfirmedBy ? `${item.newConfirmedBy} · ${item.newConfirmedAt ? auditTime.format(new Date(item.newConfirmedAt)) : 'time unavailable'}` : 'Unconfirmed', item.editedBy] }))} />
    </Panel>
  </>
}

function BankTransferPanel({ run }) {
  const [readiness, setReadiness] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function load() {
    setError('')
    try { setReadiness(await api(`/payroll/runs/${run.id}/bank-transfer/readiness`)) }
    catch (failure) { setError(failure.message) }
  }
  useEffect(() => { load() }, [run.id])
  async function download() {
    setBusy(true); setError('')
    try {
      const response = await fetch(`/api/payroll/runs/${run.id}/bank-transfer.csv`, { cache: 'no-store' })
      if (!response.ok) {
        const details = await response.json().catch(() => ({}))
        throw new Error(details.message || 'Could not download the bank transfer file.')
      }
      const file = await response.blob()
      const href = URL.createObjectURL(file)
      const link = document.createElement('a')
      link.href = href; link.download = `workharbor-bank-transfer-${run.periodYear}-${String(run.periodMonth).padStart(2, '0')}.csv`
      document.body.appendChild(link); link.click(); link.remove(); URL.revokeObjectURL(href)
      await load()
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }
  return <Panel title="Bank transfer file" description="Download a CSV for this approved or paid payroll. WorkHarbor does not connect to or submit payments to a bank.">
    {error && <p className="feedback error" role="alert">{error}</p>}
    {readiness && <>
      <p className={readiness.canDownload ? 'feedback success' : 'feedback warning'} role="status">{readiness.message}</p>
      {readiness.missingEmployees.length > 0 && <Table headings={['Employee','Missing details']} empty="All employee bank details are complete."
        rows={readiness.missingEmployees.map((item) => ({ id: item.employeeId, cells: [item.employeeName,
          [item.missingAccountNumber && 'account number', item.missingIfsc && 'IFSC'].filter(Boolean).join(', ')] }))} />}
      <div className="form-actions"><button className="secondary" onClick={load}>Refresh readiness</button>
        <button className="primary" disabled={!readiness.canDownload || busy} onClick={download}>{busy ? 'Preparing…' : 'Download bank transfer CSV'}</button></div>
    </>}
  </Panel>
}

function StatutoryReportsPanel({ run, esiEnabled, pfEnabled }) {
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  async function download(type) {
    setBusy(type); setError('')
    try {
      const response = await fetch(`/api/payroll/runs/${run.id}/statutory-report.csv?type=${type}`, { cache: 'no-store' })
      if (!response.ok) {
        const details = await response.json().catch(() => ({}))
        throw new Error(details.message || `Could not download the ${type} report.`)
      }
      const file = await response.blob()
      const href = URL.createObjectURL(file)
      const link = document.createElement('a')
      link.href = href; link.download = `workharbor-${type.toLowerCase()}-${run.periodYear}-${String(run.periodMonth).padStart(2, '0')}.csv`
      document.body.appendChild(link); link.click(); link.remove(); URL.revokeObjectURL(href)
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }
  return <Panel title="Statutory contribution reports" description="Review calculated monthly amounts and download a CSV for your payroll filing workflow. WorkHarbor does not submit statutory returns or remittances.">
    {error && <p className="feedback error" role="alert">{error}</p>}
    <div className="button-row">
      <button className="secondary" disabled={!esiEnabled || Boolean(busy)} onClick={() => download('ESI')}>{busy === 'ESI' ? 'Preparing ESI…' : 'Download ESI report'}</button>
      <button className="secondary" disabled={!pfEnabled || Boolean(busy)} onClick={() => download('PF')}>{busy === 'PF' ? 'Preparing PF…' : 'Download PF report'}</button>
    </div>
    {!esiEnabled && !pfEnabled && <p className="muted">Enable ESI or PF in Payroll settings to create statutory contribution lines and reports.</p>}
    <p className="muted">The wage ceilings, rates, and exemptions are configurable assumptions. Confirm applicable coverage and values with your CA before relying on a report.</p>
  </Panel>
}

function FullFinalSettlementPanel({ people, settlements = [], leaveEncashment = [], gratuityConfig, currency = 'INR', refresh }) {
  const [error, setError] = useState('')
  const [calculatorResult, setCalculatorResult] = useState(null)
  const [editingLineId, setEditingLineId] = useState('')
  const employeeOptions = people.filter((person) => person.role === 'EMPLOYEE')
  const money = (amount, code = currency) => new Intl.NumberFormat('en-IN', {
    style: 'currency', currency: code, minimumFractionDigits: 2,
  }).format(Number(amount || 0))

  async function toggleEncashment(setting) {
    try {
      await api(`/payroll/leave-encashment/${setting.leaveTypeId}`, { method: 'PUT', body: { encashable: !setting.encashable } })
      setError(''); refresh()
    } catch (failure) { setError(failure.message) }
  }

  async function calculateGratuity(event) {
    event.preventDefault(); setError(''); setCalculatorResult(null)
    const values = Object.fromEntries(new FormData(event.currentTarget))
    try {
      const result = await api('/payroll/gratuity/calculate', { method: 'POST', body: {
        employeeId: values.employeeId, lastWorkingDay: values.lastWorkingDay, fixedTerm: values.fixedTerm === 'true',
      } })
      setCalculatorResult(result)
    } catch (failure) { setError(failure.message) }
  }

  async function addLine(event, settlement) {
    event.preventDefault(); setError('')
    const form = event.currentTarget
    const values = Object.fromEntries(new FormData(form))
    values.amount = Number(values.amount)
    try {
      await api(`/payroll/settlements/${settlement.id}/lines`, { method: 'POST', body: values })
      form.reset(); refresh()
    } catch (failure) { setError(failure.message) }
  }

  async function transition(settlement, action) {
    setError('')
    try { await api(`/payroll/settlements/${settlement.id}/${action}`, { method: 'POST', body: {} }); refresh() }
    catch (failure) { setError(failure.message) }
  }

  async function removeLine(settlement, line) {
    setError('')
    try { await api(`/payroll/settlements/${settlement.id}/lines/${line.id}`, { method: 'DELETE' }); refresh() }
    catch (failure) { setError(failure.message) }
  }

  async function editLine(event, settlement, line) {
    event.preventDefault(); setError('')
    const values = Object.fromEntries(new FormData(event.currentTarget)); values.amount = Number(values.amount)
    try {
      await api(`/payroll/settlements/${settlement.id}/lines/${line.id}`, { method: 'PATCH', body: values })
      setEditingLineId(''); refresh()
    } catch (failure) { setError(failure.message) }
  }

  return <>
    {error && <p className="feedback error" role="alert">{error}</p>}
    <Panel title="Leave encashment setup" description="Choose which paid leave types can be encashed when an employee exits. The salary basis and access window are company settings above.">
      <p className="muted">Per-day leave rate = Basic or Gross monthly salary ÷ the loss-of-pay divisor. For example, ₹30,000 ÷ 30 = ₹1,000 per leave day. Confirm your policy with your CA.</p>
      <Table headings={['Leave type','Paid','Encashable','Action']} empty="No leave types are configured."
        rows={leaveEncashment.map((setting) => ({ id: setting.leaveTypeId, cells: [setting.name, setting.paid ? 'Yes' : 'No', setting.encashable ? 'Yes' : 'No',
          setting.paid ? <button className="text-button" onClick={() => toggleEncashment(setting)}>{setting.encashable ? 'Disable encashment' : 'Allow encashment'}</button> : 'Unavailable for unpaid leave'] }))} />
    </Panel>
    <Panel title="Standalone gratuity calculator" description="Calculate from the employee’s last drawn statutory wage base (Item 4). This calculator does not create a settlement.">
      <form className="panel-form" onSubmit={calculateGratuity}><div className="form-grid">
        <Field label="Employee"><select name="employeeId" required defaultValue=""><option value="" disabled>Choose an employee</option>{employeeOptions.map((person) => <option key={person.id} value={person.id}>{person.name} · {person.startDate || 'start date missing'}</option>)}</select></Field>
        <Field label="Calculation date"><input name="lastWorkingDay" type="date" defaultValue={localToday()} required /></Field>
        <Field label="Employment type"><select name="fixedTerm" defaultValue="false"><option value="false">Regular employee</option><option value="true">Fixed-term employee</option></select></Field>
      </div><button className="secondary" type="submit">Calculate gratuity</button></form>
      {gratuityConfig && <p className="feedback warning">Central assumptions (confirm with CA): company headcount {gratuityConfig.minimumCompanyEmployees}+; service {gratuityConfig.regularMinimumServiceYears} years regular / {gratuityConfig.fixedTermMinimumServiceYears} year fixed-term; cap {money(gratuityConfig.maximumBenefitInr, 'INR')}; wage base is statutory wages.</p>}
      {calculatorResult && <div className="panel-inset" aria-live="polite"><h3>{calculatorResult.eligible ? 'Gratuity estimate' : 'Not currently eligible'}</h3>
        <p>{calculatorResult.employeeName} · {calculatorResult.completedServiceYears} completed year(s) · {calculatorResult.companyEmployeeCount} company employees</p>
        <p>Monthly statutory wages <strong>{money(calculatorResult.monthlyStatutoryWages, calculatorResult.currency)}</strong></p>
        <p>Uncapped formula amount <strong>{money(calculatorResult.uncappedGratuity, calculatorResult.currency)}</strong></p>
        <p>Configured cap <strong>{money(calculatorResult.capInr, 'INR')}</strong></p>
        <p>Estimated gratuity <strong>{money(calculatorResult.gratuity, calculatorResult.currency)}</strong></p>
        <p className="muted">{calculatorResult.note}</p></div>}
    </Panel>
    <Panel title="Full and final settlements" description="Offboarding creates a draft for the Company Owner to review. Check each amount, add other earnings or deductions with a reason, approve, then mark it paid.">
      {settlements.length === 0 && <p className="empty">No final settlements yet. Start one by offboarding an employee from People.</p>}
      {settlements.map((settlement) => <div className="payroll-row" key={settlement.id}>
        <h3>{settlement.employeeName} <span className="badge">{settlement.status}</span></h3>
        {settlement.status === 'PAID' && <div className="payslip" id={`final-settlement-slip-${settlement.id}`}>
          <header className="payslip-header"><img src="/api/company-profile/logo" alt="Company logo" onError={(event) => { event.currentTarget.hidden = true }} />
            <div><h2>{settlement.legalName || 'Full and final settlement'}</h2><p>Full and final settlement · {settlement.employeeName} · {settlement.currency} · Last working day {formatDate(settlement.lastWorkingDay)}</p></div></header>
          <h3>Final settlement calculation</h3>
          <p>Salary for worked days ({settlement.workedCalendarDays} calendar days) <strong>{money(settlement.salaryWorkedAmount, settlement.currency)}</strong></p>
          <p>Loss-of-pay ({settlement.salaryLopDays} days) <strong>-{money(settlement.salaryLopDeduction, settlement.currency)}</strong></p>
          <p>Salary payable <strong>{money(settlement.salaryPayable, settlement.currency)}</strong></p>
          <p>Leave encashment ({settlement.leaveEncashmentDays} days · {settlement.leaveEncashmentBasis.toLowerCase()} basis) <strong>{money(settlement.leaveEncashmentAmount, settlement.currency)}</strong></p>
          <p>Gratuity ({settlement.gratuityServiceYears} completed years · statutory wage base) <strong>{money(settlement.gratuityAmount, settlement.currency)}</strong></p>
          {settlement.lines.map((line) => <p key={line.id}>{line.name} {line.lineType === 'DEDUCTION' ? '−' : '+'}<strong>{money(line.amount, settlement.currency)}</strong></p>)}
          <h2>Final amount <strong>{money(settlement.netAmount, settlement.currency)}</strong></h2>
        </div>}
        <p>Last working day {formatDate(settlement.lastWorkingDay)} · {settlement.exitReason.toLowerCase().replaceAll('_', ' ')} · Notice {settlement.noticeDaysServed}/{settlement.noticePeriodDays} days</p>
        <div className="panel-inset">
          <h4>Calculation review</h4>
          <p>Salary for worked days ({settlement.workedCalendarDays} calendar days): {money(settlement.salaryWorkedAmount, settlement.currency)}</p>
          <p>Loss of pay ({settlement.salaryLopDays} days): −{money(settlement.salaryLopDeduction, settlement.currency)} · Salary payable: {money(settlement.salaryPayable, settlement.currency)}</p>
          <p>Leave encashment ({settlement.leaveEncashmentDays} days at {money(settlement.leaveEncashmentRate, settlement.currency)}/day): {money(settlement.leaveEncashmentAmount, settlement.currency)}</p>
          <p>Gratuity ({settlement.gratuityServiceYears} completed years on ₹{Number(settlement.gratuityWageBase).toFixed(2)} statutory wages): {money(settlement.gratuityAmount, settlement.currency)}</p>
          <p className="muted">{settlement.gratuityNote}</p>
          <Table headings={['Type','Line','Amount','Reason','Action']} empty="No notice or manual lines." rows={settlement.lines.map((line) => ({ id: line.id,
            cells: [line.lineType.toLowerCase(), line.name, `${line.lineType === 'DEDUCTION' ? '−' : '+'}${money(line.amount, settlement.currency)}`, line.reason,
              settlement.status === 'DRAFT' ? <>{editingLineId === line.id ? <button className="text-button" onClick={() => setEditingLineId('')}>Cancel</button> : <button className="text-button" onClick={() => setEditingLineId(line.id)}>Edit</button>}{line.sourceAdvanceId ? <span className="muted"> · linked balance</span> : <button className="text-button danger" onClick={() => removeLine(settlement, line)}>Remove</button>}</> : '—'] }))} />
          {settlement.status === 'DRAFT' && settlement.lines.filter((line) => editingLineId === line.id).map((line) => <form className="panel-form" key={`edit-${line.id}`} onSubmit={(event) => editLine(event, settlement, line)}>
            <h4>Edit {line.sourceAdvanceId ? 'advance recovery' : 'settlement line'}</h4><div className="form-grid">
              <Field label="Line name"><input name="name" maxLength={120} defaultValue={line.name} required /></Field>
              <Field label="Amount"><input name="amount" type="number" min="0.01" step="0.01" defaultValue={line.amount} required /></Field>
              <Field label="Reason"><input name="reason" maxLength={500} defaultValue={line.reason} required /></Field>
            </div><button className="secondary" type="submit">Save line changes</button>
            {line.sourceAdvanceId && <p className="muted">You can reduce this recovery. Any balance not recovered by the paid settlement remains recorded as outstanding; the recovery cannot exceed the current balance.</p>}
          </form>)}
          {settlement.status === 'DRAFT' && <form className="panel-form" onSubmit={(event) => addLine(event, settlement)}>
            <h4>Add manual earning or recovery</h4><div className="form-grid">
              <Field label="Line type"><select name="lineType"><option value="EARNING">Earning</option><option value="DEDUCTION">Deduction / recovery</option></select></Field>
              <Field label="Name"><input name="name" maxLength="120" required placeholder="For example, outstanding advance" /></Field>
              <Field label="Amount"><input name="amount" type="number" min="0.01" step="0.01" required /></Field>
              <Field label="Reason"><input name="reason" maxLength="500" required /></Field>
            </div><button className="secondary" type="submit">Add line</button>
          </form>}
          <h3>Settlement total: {money(settlement.netAmount, settlement.currency)}</h3>
          {settlement.status === 'DRAFT' && <button className="primary" onClick={() => transition(settlement, 'approve')}>Approve settlement</button>}
          {settlement.status === 'APPROVED' && <button className="primary" onClick={() => transition(settlement, 'paid')}>Mark paid and issue final payslip</button>}
          {settlement.status === 'PAID' && <button className="secondary" onClick={() => {
            const slip = document.getElementById(`final-settlement-slip-${settlement.id}`)
            if (!slip) return
            const originalId = slip.id
            slip.id = 'payslip'
            window.addEventListener('afterprint', () => { slip.id = originalId }, { once: true })
            window.print()
          }}>Print / Save final payslip as PDF</button>}
        </div>
      </div>)}
      <p className="muted">Outstanding advance and loan balances are added automatically as linked recovery lines. You can edit each amount up to the outstanding balance. Paid settlement recoveries update the remaining balance.</p>
    </Panel>
  </>
}

function PayrollEmployeeExtrasPanel({ people, advances = [], bonuses = [], currency = 'INR', refresh }) {
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const employees = people.filter((person) => ['MANAGER', 'EMPLOYEE'].includes(person.role))
  const money = (amount) => new Intl.NumberFormat('en-IN', { style: 'currency', currency, minimumFractionDigits: 2 }).format(Number(amount || 0))
  async function addAdvance(event) {
    event.preventDefault(); setError(''); setMessage('')
    const form = event.currentTarget
    const body = Object.fromEntries(new FormData(form)); body.amount = Number(body.amount); body.installments = Number(body.installments)
    try {
      await api('/payroll/advances', { method: 'POST', body }); form.reset()
      setMessage('Advance or loan saved. Its fixed repayment is now a managed payroll deduction rule.'); refresh()
    } catch (failure) { setError(failure.message) }
  }
  async function addBonus(event) {
    event.preventDefault(); setError(''); setMessage('')
    const form = event.currentTarget
    const body = Object.fromEntries(new FormData(form)); body.amount = Number(body.amount)
    try {
      await api('/payroll/bonuses', { method: 'POST', body }); form.reset()
      setMessage('Bonus scheduled for the selected payroll month.'); refresh()
    } catch (failure) { setError(failure.message) }
  }
  async function removeBonus(bonus) {
    setError(''); setMessage('')
    try { await api(`/payroll/bonuses/${bonus.id}`, { method: 'DELETE' }); setMessage('Pending bonus removed.'); refresh() }
    catch (failure) { setError(failure.message) }
  }
  return <Panel title="Bonuses, advances and loans" description="Schedule a named one-off bonus, or record an employee advance or loan with fixed monthly recovery installments.">
    {error && <p className="feedback error" role="alert">{error}</p>}{message && <p className="feedback success">{message}</p>}
    <div className="panel-inset"><h3>Schedule a bonus</h3>
      <form className="panel-form" onSubmit={addBonus}><div className="form-grid">
        <Field label="Employee"><select name="employeeId" required defaultValue=""><option value="" disabled>Choose an employee</option>{employees.map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}</select></Field>
        <Field label="Payroll month"><select name="periodMonth" defaultValue={String(new Date().getMonth() + 1)}>{Array.from({ length: 12 }, (_, index) => <option key={index + 1} value={index + 1}>{new Date(2020, index).toLocaleString(undefined, { month: 'long' })}</option>)}</select></Field>
        <Field label="Payroll year"><input name="periodYear" type="number" min="2020" max="2100" defaultValue={new Date().getFullYear()} required /></Field>
        <Field label="Payslip line name"><input name="name" maxLength={120} required placeholder="Quarterly performance bonus" /></Field>
        <Field label="Amount"><input name="amount" type="number" min="0.01" step="0.01" required /></Field>
        <Field label="Reason"><input name="reason" maxLength={500} required /></Field>
      </div><button className="secondary" type="submit" disabled={!employees.length}>Schedule bonus</button></form>
      <p className="muted">Bonus tax treatment is not calculated here. Confirm withholding and statutory treatment with your CA. A bonus must be scheduled before the payroll draft for that month is created.</p>
      <Table headings={['Employee','Period','Payslip line','Amount','Status','Action']} empty="No bonuses have been scheduled." rows={bonuses.map((bonus) => ({ id: bonus.id,
        cells: [bonus.employeeName, new Date(bonus.periodYear, bonus.periodMonth - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' }), bonus.name,
          money(bonus.amount), bonus.status.toLowerCase(), bonus.status === 'PENDING' ? <button className="text-button danger" onClick={() => removeBonus(bonus)}>Remove</button> : 'Included in payroll'] }))} />
    </div>
    <div className="panel-inset"><h3>Record an employee advance or loan</h3>
      <form className="panel-form" onSubmit={addAdvance}><div className="form-grid">
        <Field label="Employee"><select name="employeeId" required defaultValue=""><option value="" disabled>Choose an employee</option>{employees.map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}</select></Field>
        <Field label="Type"><select name="type"><option value="ADVANCE">Salary advance</option><option value="LOAN">Loan</option></select></Field>
        <Field label="Name"><input name="name" maxLength={120} required placeholder="Emergency advance" /></Field>
        <Field label="Principal amount"><input name="amount" type="number" min="0.01" step="0.01" required /></Field>
        <Field label="First recovery month"><input name="firstRecoveryMonth" type="month" defaultValue={new Date().toISOString().slice(0, 7)} required /></Field>
        <Field label="Number of monthly installments"><input name="installments" type="number" min="1" max="120" step="1" defaultValue="3" required /></Field>
      </div><button className="secondary" type="submit" disabled={!employees.length}>Save recovery schedule</button></form>
      <Table headings={['Employee','Type','Advance / loan','Original','Monthly installment','Recovered','Balance','Status']} empty="No advances or loans recorded." rows={advances.map((advance) => ({ id: advance.id,
        cells: [advance.employeeName, advance.type.toLowerCase(), advance.name, money(advance.principalAmount), money(advance.monthlyInstallment),
          `${advance.installmentsRecovered}/${advance.installmentCount}`, money(advance.outstandingBalance), advance.status.toLowerCase()] }))} />
      <p className="muted">The final installment is adjusted for rounding. A draft includes the scheduled installment as a named employee-deduction rule line. When the run is marked paid, the remaining balance updates. Unpaid balances are added to the employee’s full and final settlement.</p>
    </div>
  </Panel>
}

function MinimumWageSettingsPanel({ people, settings = [], currency = 'INR', refresh }) {
  const employees = people.filter((person) => ['MANAGER', 'EMPLOYEE'].includes(person.role))
  const [employeeId, setEmployeeId] = useState(employees[0]?.id || '')
  const [amount, setAmount] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  useEffect(() => {
    if (!employeeId && employees[0]) setEmployeeId(employees[0].id)
    const current = settings.find((setting) => setting.employeeId === employeeId)
    setAmount(current ? String(current.minimumMonthlyWage) : '')
  }, [employeeId, settings, people])
  async function save(event) {
    event.preventDefault(); setError(''); setMessage('')
    try {
      await api(`/payroll/minimum-wages/${employeeId}`, { method: 'PUT', body: { minimumMonthlyWage: Number(amount) } })
      setMessage('Monthly minimum-wage reference saved.'); refresh()
    } catch (failure) { setError(failure.message) }
  }
  return <Panel title="Minimum wage warning reference" description="Set one monthly reference amount per employee. Payroll drafts show a warning when earnings after loss-of-pay are below it; payroll approval is not blocked.">
    {error && <p className="feedback error" role="alert">{error}</p>}{message && <p className="feedback success">{message}</p>}
    <form className="panel-form" onSubmit={save}><div className="form-grid">
      <Field label="Employee"><select value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} required><option value="" disabled>Choose an employee</option>{employees.map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}</select></Field>
      <Field label={`Monthly reference (${currency})`}><input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required /></Field>
    </div><button className="secondary" type="submit" disabled={!employeeId}>Save reference</button></form>
    <Table headings={['Employee','Owner-set monthly reference','Updated']} empty="No employee minimum-wage references set." rows={settings.map((setting) => ({ id: setting.employeeId,
      cells: [setting.employeeName, moneyFormat(setting.minimumMonthlyWage, currency), setting.updatedAt ? auditTime.format(new Date(setting.updatedAt)) : '—'] }))} />
    <p className="muted">Karnataka minimum rates vary by industry and zone. WorkHarbor does not hard-code a legal rate; confirm the company’s applicable reference with a CA or labour advisor.</p>
  </Panel>
}

function moneyFormat(amount, currency) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency, minimumFractionDigits: 2 }).format(Number(amount || 0))
}

function PayrollPage({ settings, runs, people, user, settlements, leaveEncashment, gratuityConfig,
                      advances = [], bonuses = [], minimumWages = [], refresh, navigate }) {
  const [config, setConfig] = useState(settings)
  const [selectedRun, setSelectedRun] = useState('')
  const selectedRunStatus = runs.find((run) => run.id === selectedRun)?.status
  const selectedRunPeriod = runs.find((run) => run.id === selectedRun)
  const originalRuns = runs.filter((run) => ['PAID', 'SUPERSEDED'].includes(run.status) && selectedRunPeriod
    && (run.periodYear < selectedRunPeriod.periodYear || (run.periodYear === selectedRunPeriod.periodYear && run.periodMonth < selectedRunPeriod.periodMonth)))
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [selectedEmployee, setSelectedEmployee] = useState('')
  const [components, setComponents] = useState([])
  const [hasSalaryRevisions, setHasSalaryRevisions] = useState(false)
  const [ownerRevisions, setOwnerRevisions] = useState([])
  const [ownerComponents, setOwnerComponents] = useState([])
  const [payPeriod, setPayPeriod] = useState({ year: new Date().getFullYear(), month: new Date().getMonth() + 1 })
  const [readiness, setReadiness] = useState(null)
  const [acknowledgeUnconfirmed, setAcknowledgeUnconfirmed] = useState(false)
  useEffect(() => { setConfig(settings) }, [settings])
  useEffect(() => {
    if (user?.role !== 'COMPANY_ADMIN') return
    let active = true
    Promise.all([api(`/people/${user.id}/salary-revisions`), api(`/people/${user.id}/pay-components`)]).then(([revisions, rows]) => {
      if (active) { setOwnerRevisions(revisions); setOwnerComponents(rows.filter((item) => item.active)) }
    }).catch(() => { if (active) { setOwnerRevisions([]); setOwnerComponents([]) } })
    return () => { active = false }
  }, [user?.id, settings.ownerSalaryEnabled, runs])
  useEffect(() => {
    let active = true
    setReadiness(null)
    setAcknowledgeUnconfirmed(false)
    api(`/payroll/attendance-readiness?year=${payPeriod.year}&month=${payPeriod.month}`)
      .then((result) => { if (active) setReadiness(result) })
      .catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [payPeriod.year, payPeriod.month, people])
  useEffect(() => {
    if (!selectedRun) { setItems([]); return }
    let active = true
    api(`/payroll/runs/${selectedRun}/items`).then((result) => { if (active) setItems(result) }).catch((failure) => setError(failure.message))
    return () => { active = false }
  }, [selectedRun, runs])
  useEffect(() => {
    if (!selectedEmployee) { setComponents([]); setHasSalaryRevisions(false); return }
    let active = true
    Promise.all([api(`/people/${selectedEmployee}/pay-components`), api(`/people/${selectedEmployee}/salary-revisions`)]).then(([result, revisions]) => {
      if (active) { setComponents(result); setHasSalaryRevisions(revisions.length > 0) }
    })
      .catch((failure) => { if (active) setError(failure.message) })
    return () => { active = false }
  }, [selectedEmployee, runs])
  async function saveSettings(event) {
    event.preventDefault()
    const body = Object.fromEntries(new FormData(event.currentTarget))
    for (const key of ['ptEnabled','lwfEnabled','ownerSalaryEnabled','esiEnabled','pfEnabled']) body[key] = body[key] === 'true'
    body.ownerSalaryStartDate = body.ownerSalaryStartDate || null
    for (const key of ['lopDayDivisor','ptSalaryThreshold','ptMonthlyAmount','ptFebruaryAmount','lwfEmployeeAmount','lwfEmployerAmount','lwfDeductionMonth','employeeDeductionWarningPercent','formerEmployeeReadOnlyDays','esiEmployeeRate','esiEmployerRate','esiWageCeiling','esiDisabledPersonCeiling','esiDailyWageExemption','pfEmployeeRate','pfEmployerRate','pfEpsRate','pfEdliRate','pfAdminRate']) body[key] = Number(body[key])
    body.pfWageCeiling = body.pfWageCeiling ? Number(body.pfWageCeiling) : null
    try {
      await api('/payroll/settings', { method: 'PUT', body })
      event.currentTarget.elements.namedItem('statutoryChangeReason').value = ''
      setError(''); refresh()
    }
    catch (failure) { setError(failure.message) }
  }
  async function createRun(event) {
    event.preventDefault()
    try { const run = await api('/payroll/runs', { method: 'POST', body: { ...payPeriod, acknowledgeUnconfirmedAttendance: acknowledgeUnconfirmed } }); setSelectedRun(run.id); setError(''); refresh() }
    catch (failure) { setError(failure.message) }
  }
  async function transition(run, action) {
    try { await api(`/payroll/runs/${run.id}/${action}`, { method: 'POST', body: {} }); setError(''); refresh() }
    catch (failure) { setError(failure.message) }
  }
  async function addComponent(event) {
    event.preventDefault()
    const form = event.currentTarget
    const body = Object.fromEntries(new FormData(form)); body.monthlyAmount = Number(body.monthlyAmount)
    body.countsAsWages = body.countsAsWages === 'on' ? true : null
    try {
      const component = await api(`/people/${selectedEmployee}/pay-components`, { method: 'POST', body })
      setComponents((current) => [...current, component].sort((left, right) => left.componentType.localeCompare(right.componentType) || left.name.localeCompare(right.name)))
      form.reset(); setError('')
    }
    catch (failure) { setError(failure.message) }
  }
  async function toggleComponentWageFlag(component) {
    const countsAsWages = !component.countsAsWages
    try {
      await api(`/pay-components/${component.id}/wage-classification`, { method: 'PATCH', body: { countsAsWages } })
      setComponents((current) => current.map((item) => item.id === component.id ? { ...item, countsAsWages } : item))
      setError('')
    } catch (failure) { setError(failure.message) }
  }
  return <>
    {error && <p className="feedback error" role="alert">{error}</p>}
    <Panel title="Payroll settings" description="Karnataka professional tax is calculated using the configured salary threshold and monthly rates. Manage recurring deductions and employer contributions in the Payroll rules section below.">
      <form className="panel-form" onSubmit={saveSettings}><div className="form-grid">
        <Field label="Legal company name"><input name="legalName" maxLength="160" defaultValue={config.legalName || ''} /></Field>
        <Field label="Company PAN"><input name="companyPan" maxLength="10" defaultValue={config.companyPan || ''} placeholder="ABCDE1234F" /></Field>
        <Field label="Company TAN (optional)"><input name="companyTan" maxLength="10" defaultValue={config.companyTan || ''} placeholder="ABCD12345E" /></Field>
        <Field label="Registered address"><input name="registeredAddress" maxLength="500" defaultValue={config.registeredAddress || ''} /></Field>
        <Field label="Payroll state"><input name="stateCode" maxLength="2" defaultValue={config.stateCode} required /></Field>
        <Field label="Currency"><input name="currency" maxLength="3" defaultValue={config.currency} required /></Field>
        <Field label="PF establishment code (optional)"><input name="pfEstablishmentCode" maxLength="40" defaultValue={config.pfEstablishmentCode || ''} /></Field>
        <Field label="ESI code (optional)"><input name="esiCode" maxLength="40" defaultValue={config.esiCode || ''} /></Field>
        <Field label="Loss-of-pay divisor (days)"><input name="lopDayDivisor" type="number" min="1" max="31" step="0.01" defaultValue={config.lopDayDivisor} required /></Field>
        <Field label="I also receive a salary"><select name="ownerSalaryEnabled" defaultValue={String(Boolean(config.ownerSalaryEnabled))}><option value="false">No</option><option value="true">Yes — include me in payroll</option></select></Field>
        <Field label="Owner salary start date"><input name="ownerSalaryStartDate" type="date" defaultValue={config.ownerSalaryStartDate || ''} /></Field>
        <Field label="Leave encashment salary basis"><select name="leaveEncashmentBasis" defaultValue={config.leaveEncashmentBasis || 'BASIC'}><option value="BASIC">Basic salary</option><option value="GROSS">Gross salary</option></select></Field>
        <Field label="Former employee read-only payslip access (days)"><input name="formerEmployeeReadOnlyDays" type="number" min="0" max="365" defaultValue={config.formerEmployeeReadOnlyDays ?? 90} required /></Field>
        <Field label="Karnataka professional tax"><select name="ptEnabled" defaultValue={String(config.ptEnabled)}><option value="true">Calculate automatically</option><option value="false">Disabled</option></select></Field>
        <Field label="PT monthly threshold (₹)"><input name="ptSalaryThreshold" type="number" min="0" step="0.01" defaultValue={config.ptSalaryThreshold} required /></Field>
        <Field label="PT monthly amount (₹)"><input name="ptMonthlyAmount" type="number" min="0" step="0.01" defaultValue={config.ptMonthlyAmount} required /></Field>
        <Field label="PT February amount (₹)"><input name="ptFebruaryAmount" type="number" min="0" step="0.01" defaultValue={config.ptFebruaryAmount} required /></Field>
        <Field label="Karnataka LWF"><select name="lwfEnabled" defaultValue={String(config.lwfEnabled)}><option value="false">Not enabled (confirm applicability first)</option><option value="true">Enabled for this company</option></select></Field>
        <Field label="LWF employee share (₹)"><input name="lwfEmployeeAmount" type="number" min="0" step="0.01" defaultValue={config.lwfEmployeeAmount} required /></Field>
        <Field label="LWF employer share (₹)"><input name="lwfEmployerAmount" type="number" min="0" step="0.01" defaultValue={config.lwfEmployerAmount} required /></Field>
        <Field label="LWF deduction month"><select name="lwfDeductionMonth" defaultValue={String(config.lwfDeductionMonth)}>{Array.from({ length: 12 }, (_, index) => <option key={index + 1} value={index + 1}>{new Date(2020, index).toLocaleString(undefined, { month: 'long' })}</option>)}</select></Field>
        <Field label="Deduction warning threshold (% of earned pay)"><input name="employeeDeductionWarningPercent" type="number" min="0" max="100" step="0.01" defaultValue={config.employeeDeductionWarningPercent ?? 50} required /></Field>
        <Field label="Statutory rule rounding (confirm with CA)"><select name="statutoryRoundingMode" defaultValue={config.statutoryRoundingMode || 'HALF_UP_2_DECIMALS'}><option value="HALF_UP_2_DECIMALS">2 decimals, half up</option><option value="CEILING_RUPEE">Round up to whole rupee</option></select></Field>
        <Field label="ESI applies to this company"><select name="esiEnabled" defaultValue={String(Boolean(config.esiEnabled))}><option value="true">Enabled</option><option value="false">Disabled</option></select></Field>
        <Field label="PF applies to this company"><select name="pfEnabled" defaultValue={String(Boolean(config.pfEnabled))}><option value="true">Enabled</option><option value="false">Disabled</option></select></Field>
        <Field label="Reason for changing ESI/PF applicability"><input name="statutoryChangeReason" maxLength="500" placeholder="Required only when enabling or disabling ESI/PF" /></Field>
        <Field label="ESI employee rate (%)"><input name="esiEmployeeRate" type="number" min="0" max="100" step="0.0001" defaultValue={config.esiEmployeeRate ?? 0.75} required /></Field>
        <Field label="ESI employer rate (%)"><input name="esiEmployerRate" type="number" min="0" max="100" step="0.0001" defaultValue={config.esiEmployerRate ?? 3.25} required /></Field>
        <Field label="ESI monthly wage ceiling (₹)"><input name="esiWageCeiling" type="number" min="1" step="0.01" defaultValue={config.esiWageCeiling ?? 21000} required /></Field>
        <Field label="ESI ceiling for eligible employees with disabilities (₹)"><input name="esiDisabledPersonCeiling" type="number" min="1" step="0.01" defaultValue={config.esiDisabledPersonCeiling ?? 25000} required /></Field>
        <Field label="ESI employee-share daily exemption (₹)"><input name="esiDailyWageExemption" type="number" min="0" step="0.01" defaultValue={config.esiDailyWageExemption ?? 176} required /></Field>
        <Field label="PF wage ceiling (₹ · confirm with CA)"><input name="pfWageCeiling" type="number" min="1" step="0.01" defaultValue={config.pfWageCeiling || ''} placeholder="Required before enabling PF" /></Field>
        <Field label="PF employee rate (%)"><input name="pfEmployeeRate" type="number" min="0" max="100" step="0.0001" defaultValue={config.pfEmployeeRate ?? 12} required /></Field>
        <Field label="PF employer rate (%)"><input name="pfEmployerRate" type="number" min="0" max="100" step="0.0001" defaultValue={config.pfEmployerRate ?? 12} required /></Field>
        <Field label="Employer EPS rate (%)"><input name="pfEpsRate" type="number" min="0" max="100" step="0.0001" defaultValue={config.pfEpsRate ?? 8.33} required /></Field>
        <Field label="Employer EDLI rate (%)"><input name="pfEdliRate" type="number" min="0" max="100" step="0.0001" defaultValue={config.pfEdliRate ?? 0.5} required /></Field>
        <Field label="PF administration rate (%)"><input name="pfAdminRate" type="number" min="0" max="100" step="0.0001" defaultValue={config.pfAdminRate ?? 0.5} required /></Field>
      </div><button className="primary" type="submit">Save payroll settings</button><p className="muted">ESI defaults on at 10 employees and PF at 20 employees; the Company Owner can change either setting. A reason is required when changing applicability. Excluding an eligible employee from ESI also requires a reason on that employee’s payroll details. Statutory rates, coverage, wage ceilings, exemptions, and rounding need CA confirmation.</p><p className="muted">If enabled, your Company Owner account is linked to a payroll employee record and included in new payroll drafts from the start date. Directors and partners may be treated differently for tax and statutory contributions. Confirm with your CA. Turning this off keeps old payroll runs and payslips.</p><p className="muted">Leave encashment uses the loss-of-pay divisor as its per-day rate divisor. Former employees can view only paid payslips and paid full and final settlements for the configured period, then sign-in is disabled.</p><p className="muted">LWF is disabled until the Company Owner confirms coverage. Statutory wages use counted wage components or the 50% total-remuneration floor. Confirm this calculation with a CA. WorkHarbor prepares calculations and payslips; statutory filing and remittance are not performed here.</p></form>
    </Panel>
    {config.ownerSalaryEnabled && user && <SalaryRevisionPanel employee={{ id: user.id, name: user.name }}
      profile={{ salaryAmount: ownerRevisions[0]?.monthlyAmount ?? null, salaryCurrency: config.currency || 'INR', payFrequency: 'MONTHLY' }}
      revisions={ownerRevisions} components={ownerComponents} refresh={refresh} />}
    <BankDetailsPanel employees={people} owner />
    <PayrollEmployeeExtrasPanel people={people} advances={advances} bonuses={bonuses} currency={config.currency || 'INR'} refresh={refresh} />
    <MinimumWageSettingsPanel people={people} settings={minimumWages} currency={config.currency || 'INR'} refresh={refresh} />
    <Panel title="Monthly pay components" description="For an employee without salary revisions, configure their starting recurring components here. Later changes belong in the employee HR record’s effective-dated salary revision.">
      <form className="panel-form" onSubmit={addComponent}><div className="form-grid">
        <Field label="Employee"><select value={selectedEmployee} onChange={(event) => setSelectedEmployee(event.target.value)} required><option value="">Choose an employee</option>{people.map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}</select></Field>
        <Field label="Component name"><input name="name" maxLength="100" required /></Field>
        <Field label="Type"><select name="componentType"><option value="EARNING">Earning</option><option value="EMPLOYEE_DEDUCTION">Employee deduction</option><option value="EMPLOYER_CONTRIBUTION">Employer contribution</option></select></Field>
        <Field label="Monthly amount"><input name="monthlyAmount" type="number" min="0" step="0.01" required /></Field>
        <Field label="Reference code (optional)"><input name="statutoryCode" maxLength="20" /></Field>
        <label className="checkbox-line"><input type="checkbox" name="countsAsWages" /> Count this earning as wages</label>
      </div><button className="secondary" type="submit" disabled={!selectedEmployee || hasSalaryRevisions}>Add component</button></form>
      {hasSalaryRevisions && <p className="feedback">This employee already has salary history. Use People → HR record → Salary and effective-dated revisions to change salary components.</p>}
      <p className="muted">Base salary always counts as wages. Basic and dearness allowance components default to included; other earning components default to excluded. Change the classification below when needed.</p>
      {selectedEmployee && <div className="panel-inset"><h3>Existing components</h3><Table headings={['Name','Type','Monthly amount','Statutory wage base','Action']} empty="No pay components have been added for this employee."
        rows={components.map((component) => ({ id: component.id, cells: [component.name, component.componentType.replaceAll('_', ' ').toLowerCase(), `${config.currency} ${Number(component.monthlyAmount).toFixed(2)}`, component.countsAsWages ? 'Included' : 'Excluded',
          <button className="text-button" disabled={hasSalaryRevisions} onClick={() => toggleComponentWageFlag(component)}>{component.countsAsWages ? 'Exclude from wage base' : 'Include in wage base'}</button>] }))} /></div>}
    </Panel>
    <PayrollRulesPanel people={people} />
    <FullFinalSettlementPanel people={people} settlements={settlements} leaveEncashment={leaveEncashment}
      gratuityConfig={gratuityConfig} currency={config.currency || 'INR'} refresh={refresh} />
    <Panel title="Create payroll run" description="Review attendance first. Creating a draft locks that month until the Owner reopens it with a reason.">
      <form className="panel-form" onSubmit={createRun}><div className="inline-form"><Field label="Month"><select value={payPeriod.month} onChange={(event) => setPayPeriod((period) => ({ ...period, month: Number(event.target.value) }))}>{Array.from({ length: 12 }, (_, index) => <option key={index + 1} value={index + 1}>{new Date(2020, index).toLocaleString(undefined, { month: 'long' })}</option>)}</select></Field><Field label="Year"><input type="number" min="2020" max="2100" value={payPeriod.year} onChange={(event) => setPayPeriod((period) => ({ ...period, year: Number(event.target.value) }))} /></Field></div>
        {readiness?.missingSalary?.length > 0 && <div className="panel-inset attendance-warning"><h3>Payroll compensation needs attention</h3><p>Set an effective monthly salary for these people before creating this payroll draft. This prevents anyone from being left out of payroll.</p>
          <Table headings={['Employee','Issue']} empty="Everyone has a monthly salary for this period." rows={readiness.missingSalary.map((person) => ({ id: person.employeeId, cells: [person.employeeName, person.reason] }))} />
          <button type="button" className="text-button" onClick={() => navigate('people')}>Open People to add salary revisions</button></div>}
        {readiness && readiness.missingSalary?.length === 0 && <p className="feedback success">Every active payroll member has an effective monthly salary for this period.</p>}
        {readiness && readiness.unconfirmed.length > 0 && <div className="panel-inset attendance-warning"><h3>Attendance needs attention</h3><p>{readiness.unconfirmed.length} employee(s) have no attendance recorded or have unconfirmed entries for this month.</p><Table headings={['Employee','Reporting manager','Issue']} empty="All attendance is confirmed." rows={readiness.unconfirmed.map((person) => ({ id: person.employeeId, cells: [person.employeeName, person.managerName || '—', person.reason] }))} />
          <label className="checkbox-line"><input type="checkbox" checked={acknowledgeUnconfirmed} onChange={(event) => setAcknowledgeUnconfirmed(event.target.checked)} /> I reviewed this list and want to create the draft anyway.</label></div>}
        {readiness && readiness.unconfirmed.length === 0 && <p className="feedback success">All active employees and managers with attendance records for this month are confirmed.</p>}
        <button className="primary" type="submit" disabled={!readiness || readiness.missingSalary?.length > 0 || (readiness.unconfirmed.length > 0 && !acknowledgeUnconfirmed)}>Prepare draft</button></form>
    </Panel>
    <Panel title="Payroll history"><Table headings={['Period','Revision','Employees','Gross','Net','Status','Attendance','Deduction warning','Actions']} empty="No payroll runs yet." rows={runs.map((run) => ({ id: run.id, cells: [new Date(run.periodYear, run.periodMonth - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' }), `${run.revision || 1}${run.revision > 1 && run.revisionDate ? ` · ${formatDate(run.revisionDate)}` : ''}`, run.employeeCount, `${run.currency} ${Number(run.grossTotal).toFixed(2)}`, `${run.currency} ${Number(run.netTotal).toFixed(2)}`, <span className={`status ${run.status.toLowerCase()}`}>{statusLabel(run.status)}</span>, run.needsRecalculation ? 'Needs recalculation' : '—', run.deductionWarningCount > 0 ? <span className="feedback warning">{run.deductionWarningCount} employee(s) over threshold</span> : '—', <><button className="text-button" onClick={() => setSelectedRun(run.id)}>{selectedRun === run.id ? 'Selected' : 'Review'}</button>{run.status === 'DRAFT' && run.needsRecalculation && <button className="text-button" onClick={() => transition(run, 'recalculate')}>Recalculate</button>}{run.status === 'DRAFT' && !run.needsRecalculation && <button className="text-button" onClick={() => transition(run, 'approve')}>Approve</button>}{run.status === 'APPROVED' && <button className="text-button" onClick={() => transition(run, 'paid')}>Mark paid</button>}</>] }))} /></Panel>
    {selectedRunPeriod && ['APPROVED', 'PAID'].includes(selectedRunStatus) && <>
      <BankTransferPanel run={selectedRunPeriod} />
      <StatutoryReportsPanel run={selectedRunPeriod} esiEnabled={config.esiEnabled} pfEnabled={config.pfEnabled} />
    </>}
    {selectedRun && <Panel title="Review payroll details" description={selectedRunStatus === 'PAID' ? 'This run is paid. You can open a reasoned correction revision; the original payslips remain in history.' : 'Adjust variable pay, loss-of-pay days, tax withholding, and other deductions before approval.'}>
      {selectedRunStatus === 'PAID' && <ActionForm className="panel-form" button="Open correction revision" onSave={(body) => api(`/payroll/runs/${selectedRun}/reopen`, { method: 'POST', body: { reason: body.reason } })} onSuccess={(revised) => { setSelectedRun(revised.id); refresh() }} successMessage="A new draft revision was created from the paid payroll snapshot.">
        <p className="muted">A new draft copies the original payroll calculation so you can make the correction. The previous payslip stays available and is marked superseded after the revision is paid.</p><Field label="Reason for correction"><input name="reason" maxLength="500" required placeholder="Explain what must be corrected" /></Field>
      </ActionForm>}
      {items.map((item) => <div className="payroll-row" key={item.id}><h3>{item.employeeName} <span>{item.workEmail}</span></h3><p>Base {config.currency} {Number(item.baseSalary).toFixed(2)} · Recurring earnings {Number(item.recurringEarnings).toFixed(2)} · Gross {Number(item.grossPay).toFixed(2)} · Statutory wages (confirm with CA) {item.statutoryWages == null ? '—' : `${config.currency} ${Number(item.statutoryWages).toFixed(2)}`} · Net {Number(item.netPay).toFixed(2)} · PT {Number(item.professionalTax).toFixed(2)} · LOP {Number(item.lopDays).toFixed(2)} day(s)</p>
        {item.adjustmentLines?.length > 0 && <div className="panel-inset"><h4>Net pay adjustments</h4>{item.adjustmentLines.map((line) => <p key={line.id}>{line.name} · {line.lineType.toLowerCase()}{line.originalRunId ? ` · Original: ${new Date(line.originalPeriodYear, line.originalPeriodMonth - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' })}` : ''} · Impact {config.currency} {Number(line.impact).toFixed(2)} · {line.reason}</p>)}</div>}
        {item.deductionsOverLimit && <p className="feedback warning">Employee deductions exceed the configured {config.employeeDeductionWarningPercent}% of gross earned warning threshold. Review the deductions; approval remains available.</p>}
        {item.minimumWageWarning && <p className="feedback warning">Minimum wage review: earnings after loss-of-pay are {config.currency} {Number(item.earningsAgainstMinimum).toFixed(2)}, below the Owner-set monthly reference of {config.currency} {Number(item.minimumMonthlyWage).toFixed(2)} by {config.currency} {Number(item.minimumMonthlyWage - item.earningsAgainstMinimum).toFixed(2)}. This is a warning only and does not block approval. Confirm the applicable rate with your CA; no Karnataka rate is hard-coded.</p>}
        {[...(item.deductionLines || []), ...(item.employerContributionLines || [])].map((line) => <div className="panel-inset" key={line.id}><strong>{line.name}</strong><p>{line.category === 'employer_contribution' ? 'Employer contribution; not deducted from pay' : 'Employee deduction'} · {line.valueType === 'percentage' ? `${line.value}% of ${line.basedOn?.replaceAll('_', ' ')}` : 'Fixed amount'} · {line.roundingMode === 'CEILING_RUPEE' ? 'whole-rupee ceiling' : '2-decimal half-up'} · Calculated {config.currency} {Number(line.calculatedAmount).toFixed(2)} · Current {config.currency} {Number(line.amount).toFixed(2)}{line.adjustmentReason ? ` · Adjustment: ${line.adjustmentReason}` : ''}</p>
          {selectedRunStatus === 'DRAFT' && <ActionForm className="inline-form" button="Save line adjustment" onSuccess={refresh} onSave={(body) => api(`/payroll/runs/${selectedRun}/items/${item.employeeId}/rule-lines/${line.id}`, { method: 'PATCH', body: { amount: Number(body.amount), reason: body.reason } })}>
            <Field label="Adjusted amount"><input name="amount" type="number" min="0" step="0.01" defaultValue={line.amount} /></Field><Field label="Reason"><input name="reason" maxLength="500" defaultValue={line.adjustmentReason || ''} required /></Field>
          </ActionForm>}</div>)}
        {selectedRunStatus === 'DRAFT' && <ActionForm className="panel-form" button="Save payroll row" onSuccess={refresh} onSave={(body) => api(`/payroll/runs/${selectedRun}/items/${item.employeeId}`, { method: 'PATCH', body: { variableEarnings: Number(body.variableEarnings), lopDays: Number(body.lopDays), taxWithheld: Number(body.taxWithheld), otherDeductions: Number(body.otherDeductions), notes: body.notes } })}>
          <div className="form-grid"><Field label="Variable earnings"><input name="variableEarnings" type="number" min="0" step="0.01" defaultValue={item.variableEarnings} /></Field><Field label="Loss-of-pay days"><input name="lopDays" type="number" min="0" step="0.5" defaultValue={item.lopDays} /></Field><Field label="Tax withheld"><input name="taxWithheld" type="number" min="0" step="0.01" defaultValue={item.taxWithheld} /></Field><Field label="Other deductions"><input name="otherDeductions" type="number" min="0" step="0.01" defaultValue={item.otherDeductions} /></Field><Field label="Payroll note"><input name="notes" maxLength="500" defaultValue={item.notes || ''} /></Field></div>
        </ActionForm>}
        {selectedRunStatus === 'DRAFT' && <ActionForm className="panel-form" button="Add named adjustment" onSuccess={refresh} onSave={(body) => api(`/payroll/runs/${selectedRun}/items/${item.employeeId}/adjustments`, { method: 'POST', body: { ...body, amount: Number(body.amount) } })}>
          <p className="muted">Adds a separate net-pay line. Arrears increase net pay, recovery reduces it, and correction accepts a signed amount. The original paid run stays unchanged; confirm statutory treatment with your CA.</p>
          <div className="form-grid"><Field label="Original paid run"><select name="originalRunId" required defaultValue=""><option value="">Choose an earlier paid run</option>{originalRuns.map((run) => <option key={run.id} value={run.id}>{new Date(run.periodYear, run.periodMonth - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' })} · revision {run.revision || 1}</option>)}</select></Field><Field label="Type"><select name="lineType"><option value="ARREARS">Arrears</option><option value="RECOVERY">Recovery</option><option value="CORRECTION">Correction</option></select></Field><Field label="Payslip line name"><input name="name" maxLength="120" required placeholder="March salary arrears" /></Field><Field label="Amount"><input name="amount" type="number" step="0.01" required placeholder="10000.00" /></Field><Field label="Reason"><input name="reason" maxLength="500" required placeholder="Explain this correction" /></Field></div>
        </ActionForm>}
        {!['DRAFT'].includes(selectedRunStatus) && <p className="muted">This payroll run is {selectedRunStatus?.toLowerCase()}; payroll details are read-only.</p>}
      </div>)}
    </Panel>}
  </>
}

function blankPayrollRule() {
  return { name: '', category: 'employee_deduction', kind: 'custom', valueType: 'fixed', value: '', basedOn: '',
    appliesTo: 'all_employees', employeeIds: [], startMonth: new Date().toISOString().slice(0, 7), endMonth: '',
    maxCap: '', prorateFixed: false, statutoryCode: '', reason: '' }
}

function PayrollRulesPanel({ people }) {
  const [rules, setRules] = useState([])
  const [form, setForm] = useState(blankPayrollRule)
  const [editingId, setEditingId] = useState('')
  const [selectedRuleId, setSelectedRuleId] = useState('')
  const [assignmentEmployeeId, setAssignmentEmployeeId] = useState('')
  const [assignmentIncluded, setAssignmentIncluded] = useState(true)
  const [assignmentReason, setAssignmentReason] = useState('')
  const [disableRuleId, setDisableRuleId] = useState('')
  const [disableReason, setDisableReason] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const companyPeople = people.filter((person) => ['MANAGER', 'EMPLOYEE'].includes(person.role))
  const selectedRule = rules.find((rule) => rule.id === selectedRuleId)
  useEffect(() => { loadRules() }, [])
  async function loadRules() {
    try {
      const ruleRows = await api('/payroll/rules')
      setRules(ruleRows); setError('')
    }
    catch (failure) { setError(failure.message) }
  }
  function prefill(template) {
    const formValue = blankPayrollRule()
    if (template === 'tds') Object.assign(formValue, { name: 'TDS (manual)', category: 'employee_deduction', valueType: 'fixed', value: '', appliesTo: 'selected_employees' })
    setEditingId(''); setForm(formValue); setMessage(''); setError('')
  }
  function editRule(rule) {
    setEditingId(rule.id); setSelectedRuleId(rule.id); setMessage(''); setError('')
    setForm({ name: rule.name, category: rule.category, kind: rule.kind, valueType: rule.valueType,
      value: String(rule.value), basedOn: rule.basedOn || '', appliesTo: rule.appliesTo,
      employeeIds: rule.assignments.filter((assignment) => assignment.included).map((assignment) => assignment.employeeId),
      startMonth: rule.startMonth, endMonth: rule.endMonth || '', maxCap: rule.maxCap ?? '',
      prorateFixed: rule.prorateFixed, statutoryCode: rule.statutoryCode || '', reason: '' })
  }
  async function saveRule(event) {
    event.preventDefault(); setError(''); setMessage('')
    const body = { ...form, value: Number(form.value), basedOn: form.valueType === 'percentage' ? form.basedOn : null,
      employeeIds: form.appliesTo === 'selected_employees' ? form.employeeIds : [],
      endMonth: form.endMonth || null, maxCap: form.maxCap === '' ? null : Number(form.maxCap),
      statutoryCode: form.statutoryCode || null }
    try {
      const rule = await api(editingId ? `/payroll/rules/${editingId}` : '/payroll/rules', { method: editingId ? 'PUT' : 'POST', body })
      await loadRules(); setSelectedRuleId(rule.id); setEditingId(''); setForm(blankPayrollRule()); setMessage('Payroll rule saved and recorded in the audit log.')
    } catch (failure) { setError(failure.message) }
  }
  function selectAssignmentPerson(employeeId) {
    setAssignmentEmployeeId(employeeId); setAssignmentReason('')
    const current = selectedRule?.assignments.find((assignment) => assignment.employeeId === employeeId)
    setAssignmentIncluded(current ? current.included : selectedRule?.appliesTo === 'all_employees')
  }
  async function saveAssignment(event) {
    event.preventDefault(); setError(''); setMessage('')
    try {
      const updated = await api(`/payroll/rules/${selectedRuleId}/assignments/${assignmentEmployeeId}`, {
        method: 'PUT', body: { included: assignmentIncluded, reason: assignmentReason },
      })
      setRules((current) => current.map((rule) => rule.id === updated.id ? updated : rule))
      setMessage('Employee assignment saved and recorded in the audit log.')
    } catch (failure) { setError(failure.message) }
  }
  async function setActive(rule, active) {
    setError(''); setMessage('')
    if (active) {
      try { const updated = await api(`/payroll/rules/${rule.id}/active`, { method: 'PATCH', body: { active: true, reason: 'Company Owner re-enabled this rule.' } }); setRules((current) => current.map((item) => item.id === updated.id ? updated : item)); setMessage('Rule re-enabled and recorded in the audit log.') }
      catch (failure) { setError(failure.message) }
    } else setDisableRuleId(rule.id)
  }
  async function confirmDisable(event) {
    event.preventDefault(); setError('')
    try {
      const updated = await api(`/payroll/rules/${disableRuleId}/active`, { method: 'PATCH', body: { active: false, reason: disableReason } })
      setRules((current) => current.map((rule) => rule.id === updated.id ? updated : rule)); setDisableRuleId(''); setDisableReason('')
      setMessage('Rule disabled and recorded in the audit log.')
    } catch (failure) { setError(failure.message) }
  }
  const updateForm = (key, value) => setForm((current) => ({ ...current, [key]: value }))
  return <Panel title="Payroll deduction rules" description="Set up recurring employee deductions and employer contributions. Rule changes are saved to the Company Owner audit history.">
    {error && <p className="feedback error" role="alert">{error}</p>}{message && <p className="feedback success" role="status">{message}</p>}
    <div className="button-row"><button className="secondary" onClick={() => prefill('tds')}>Set up manual TDS</button></div>
    <p className="muted">ESI and PF are calculated from Payroll settings and appear as named lines in each new payroll draft. Confirm rates, coverage, ceilings, and exemptions with your CA. TDS remains a manual rule; create a selected-employee rule when amounts differ. WorkHarbor does not calculate income tax or file statutory returns.</p>
    <form className="panel-form" onSubmit={saveRule}><h3>{editingId ? 'Edit payroll rule' : 'Create a payroll rule'}</h3><div className="form-grid">
      <Field label="Rule name"><input value={form.name} maxLength="120" onChange={(event) => updateForm('name', event.target.value)} required /></Field>
      <Field label="Category"><select value={form.category} onChange={(event) => updateForm('category', event.target.value)}><option value="employee_deduction">Employee deduction</option><option value="employer_contribution">Employer contribution</option></select></Field>
      <Field label="Rule type"><input readOnly value={form.kind === 'statutory_preset' ? 'Statutory preset' : 'Custom / manual'} /></Field>
      <Field label="Amount type"><select value={form.valueType} onChange={(event) => setForm((current) => ({ ...current, valueType: event.target.value, basedOn: event.target.value === 'fixed' ? '' : current.basedOn, prorateFixed: event.target.value === 'fixed' && current.prorateFixed }))}><option value="fixed">Fixed amount</option><option value="percentage">Percentage</option></select></Field>
      <Field label={form.valueType === 'percentage' ? 'Rate (%)' : 'Monthly amount (₹)'}><input type="number" min="0.01" max={form.valueType === 'percentage' ? '100' : undefined} step={form.valueType === 'percentage' ? '0.0001' : '0.01'} value={form.value} onChange={(event) => updateForm('value', event.target.value)} required /></Field>
      {form.valueType === 'percentage' && <Field label="Calculate from"><select value={form.basedOn} onChange={(event) => updateForm('basedOn', event.target.value)} required><option value="">Choose a pay base</option><option value="basic">Basic pay</option><option value="gross_earned">Gross earned after LOP</option><option value="statutory_wages">Statutory wages</option></select></Field>}
      <Field label="Applies to"><select value={form.appliesTo} onChange={(event) => setForm((current) => ({ ...current, appliesTo: event.target.value, employeeIds: event.target.value === 'all_employees' ? [] : current.employeeIds }))}><option value="all_employees">All employees</option><option value="selected_employees">Selected employees</option></select></Field>
      <Field label="Start month"><input type="month" value={form.startMonth} onChange={(event) => updateForm('startMonth', event.target.value)} required /></Field>
      <Field label="End month (optional)"><input type="month" value={form.endMonth} onChange={(event) => updateForm('endMonth', event.target.value)} /></Field>
      <Field label="Maximum amount per month (optional, ₹)"><input type="number" min="0.01" step="0.01" value={form.maxCap} onChange={(event) => updateForm('maxCap', event.target.value)} /></Field>
      {form.valueType === 'fixed' && <label className="checkbox-line"><input type="checkbox" checked={form.prorateFixed} onChange={(event) => updateForm('prorateFixed', event.target.checked)} /> Prorate fixed amount for partial employment months</label>}
      {form.appliesTo === 'selected_employees' && <fieldset className="panel-inset"><legend>Selected employees</legend>{companyPeople.map((person) => <label className="checkbox-line" key={person.id}><input type="checkbox" checked={form.employeeIds.includes(person.id)} onChange={(event) => updateForm('employeeIds', event.target.checked ? [...form.employeeIds, person.id] : form.employeeIds.filter((id) => id !== person.id))} /> {person.name} · {person.role.toLowerCase()}</label>)}</fieldset>}
      <Field label={form.statutoryCode ? 'Reason for rule change / statutory rate override' : 'Reason for rule change'}><input value={form.reason} maxLength="500" onChange={(event) => updateForm('reason', event.target.value)} required /></Field>
    </div><button className="primary" type="submit">{editingId ? 'Save rule changes' : 'Create rule'}</button><button className="text-button" type="button" onClick={() => { setEditingId(''); setForm(blankPayrollRule()) }}>Clear form</button></form>
    <div className="panel-inset"><h3>Company rules</h3>
      {rules.length === 0 ? <p className="muted">No payroll rules yet.</p> : rules.map((rule) => <div className="payroll-row" key={rule.id}>
        <h4>{rule.name} {!rule.active && <span className="status">Disabled</span>}</h4>
        <p>{rule.category.replaceAll('_', ' ')} · {rule.valueType === 'percentage' ? `${rule.value}% of ${rule.basedOn.replaceAll('_', ' ')}` : `₹${Number(rule.value).toFixed(2)} fixed`}
          · {rule.appliesTo === 'all_employees' ? 'All employees, with listed exceptions' : `${rule.assignments.filter((assignment) => assignment.included).length} selected`}
          · {rule.startMonth}{rule.endMonth ? ` to ${rule.endMonth}` : ' onward'} · {rule.prorateFixed ? 'fixed amount prorated' : 'no fixed proration'}</p>
        {rule.lockedRate && <p className="muted">Statutory preset rate. Changing it requires a reason and audit entry.</p>}
        {rule.warnings.map((warning) => <p className="feedback warning" key={warning}>{warning}</p>)}
        <div className="button-row"><button className="text-button" onClick={() => editRule(rule)}>Edit</button><button className="text-button" onClick={() => setSelectedRuleId(rule.id)}>Manage employees</button>
          <button className="text-button" onClick={() => setActive(rule, !rule.active)}>{rule.active ? 'Disable' : 'Re-enable'}</button></div>
        {disableRuleId === rule.id && <form className="inline-form" onSubmit={confirmDisable}>{rule.statutoryCode?.startsWith('ESI') && <p className="feedback warning">ESI usually applies to eligible employees. Disabling the rule can lead to penalties. Confirm with your CA.</p>}<Field label="Reason for disabling"><input value={disableReason} maxLength="500" onChange={(event) => setDisableReason(event.target.value)} required /></Field><button className="secondary" type="submit">Confirm disable</button><button className="text-button" type="button" onClick={() => setDisableRuleId('')}>Cancel</button></form>}
      </div>)}
    </div>
    {selectedRule && <div className="panel-inset"><h3>Employee assignment: {selectedRule.name}</h3>
      {selectedRule.statutoryCode?.startsWith('ESI') && <p className="feedback warning">ESI usually applies to eligible employees. Excluding an eligible employee can lead to penalties. Confirm with your CA and enter a reason for every change.</p>}
      <form className="inline-form" onSubmit={saveAssignment}><Field label="Employee"><select value={assignmentEmployeeId} onChange={(event) => selectAssignmentPerson(event.target.value)} required><option value="">Choose an employee</option>{companyPeople.map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}</select></Field>
        <label className="checkbox-line"><input type="checkbox" checked={assignmentIncluded} onChange={(event) => setAssignmentIncluded(event.target.checked)} /> Include this employee</label>
        <Field label="Reason for assignment change"><input value={assignmentReason} maxLength="500" onChange={(event) => setAssignmentReason(event.target.value)} required /></Field>
        <button className="secondary" type="submit" disabled={!assignmentEmployeeId}>Save assignment</button></form>
      <Table headings={['Employee','Rule applies','Reason']} empty="No employee-specific assignment changes." rows={selectedRule.assignments.map((assignment) => ({ id: assignment.employeeId, cells: [assignment.employeeName, assignment.included ? 'Included' : 'Excluded', assignment.reason || '—'] }))} />
    </div>}
  </Panel>
}

function PayslipsPage({ slips, settlements, requestedPayslip }) {
  const [selected, setSelected] = useState(null)
  const [selectedSettlement, setSelectedSettlement] = useState(null)
  const [showHistory, setShowHistory] = useState(false)
  const [historySlips, setHistorySlips] = useState(null)
  const [historyError, setHistoryError] = useState('')
  useEffect(() => {
    if (!requestedPayslip) return
    setSelected(null)
    setSelectedSettlement(null)
    setHistoryError('')
    const { documentId, documentType } = requestedPayslip
    if (documentType === 'SETTLEMENT') {
      const settlement = settlements.find((item) => item.id === documentId)
      if (settlement) setSelectedSettlement(settlement)
      else setHistoryError('This settlement payslip is unavailable.')
      return
    }
    let active = true
    api(`/payroll/payslips/${documentId}`).then((slip) => { if (active) setSelected(slip) })
      .catch((failure) => { if (active) setHistoryError(failure.message) })
    return () => { active = false }
  }, [requestedPayslip, settlements])
  async function toggleHistory() {
    if (showHistory) { setShowHistory(false); return }
    try { const result = await api('/payroll/my-payslips?includeSuperseded=true'); setHistorySlips(result); setShowHistory(true); setHistoryError('') }
    catch (failure) { setHistoryError(failure.message) }
  }
  if (selectedSettlement) return <Panel title="Full and final settlement payslip" description={`Paid ${selectedSettlement.paidAt ? auditTime.format(new Date(selectedSettlement.paidAt)) : ''} · Last working day ${formatDate(selectedSettlement.lastWorkingDay)}`}>
    <div className="payslip" id="payslip"><header className="payslip-header"><img src="/api/company-profile/logo" alt="Company logo" onError={(event) => { event.currentTarget.hidden = true }} /><div><h2>{selectedSettlement.legalName || 'Full and final settlement'}</h2><p>Full and final settlement · {selectedSettlement.employeeName} · {selectedSettlement.currency}</p></div></header>
      <h3>Final calculation</h3><p>Salary for worked days ({selectedSettlement.workedCalendarDays} calendar days) <strong>{selectedSettlement.currency} {Number(selectedSettlement.salaryWorkedAmount).toFixed(2)}</strong></p>
      <p>Loss of pay ({selectedSettlement.salaryLopDays} days) <strong>−{selectedSettlement.currency} {Number(selectedSettlement.salaryLopDeduction).toFixed(2)}</strong></p>
      <p>Salary payable <strong>{selectedSettlement.currency} {Number(selectedSettlement.salaryPayable).toFixed(2)}</strong></p>
      <p>Leave encashment ({selectedSettlement.leaveEncashmentDays} days) <strong>{selectedSettlement.currency} {Number(selectedSettlement.leaveEncashmentAmount).toFixed(2)}</strong></p>
      <p>Gratuity · statutory wages ({selectedSettlement.gratuityServiceYears} completed years) <strong>{selectedSettlement.currency} {Number(selectedSettlement.gratuityAmount).toFixed(2)}</strong></p>
      {selectedSettlement.lines.map((line) => <p key={line.id}>{line.name} {line.lineType === 'DEDUCTION' ? '−' : '+'}<strong>{selectedSettlement.currency} {Number(line.amount).toFixed(2)}</strong><small className="cell-detail">{line.reason}</small></p>)}
      <h2>Final amount <strong>{selectedSettlement.currency} {Number(selectedSettlement.netAmount).toFixed(2)}</strong></h2>
    </div><PayslipDownload id={selectedSettlement.id} settlement /> <button className="text-button" onClick={() => setSelectedSettlement(null)}>Back to payslips</button>
  </Panel>
  if (selected) return <Panel title={`${new Date(selected.periodYear, selected.periodMonth - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' })} payslip`} description={`${selected.legalName || selected.companyName} · Paid ${selected.paidAt ? auditTime.format(new Date(selected.paidAt)) : ''}`}>
    {selected.revision > 1 && <p className="feedback success">Revised payslip · Revision {selected.revision}{selected.revisionDate ? ` · ${formatDate(selected.revisionDate)}` : ''}{selected.revisionReason ? ` · ${selected.revisionReason}` : ''}</p>}{selected.runStatus === 'SUPERSEDED' && <p className="feedback warning">This older payslip has been superseded. The latest paid revision is shown by default.</p>}
    <div className="payslip" id="payslip"><header className="payslip-header"><img src="/api/company-profile/logo" alt="Company logo" onError={(event) => { event.currentTarget.hidden = true }} /><div><h2>{selected.legalName || selected.companyName}</h2><p>{selected.employeeName} · {selected.workEmail}</p></div></header><h3>Earnings</h3><p>Base salary <strong>{selected.currency} {Number(selected.baseSalary).toFixed(2)}</strong></p><p>Recurring earnings <strong>{selected.currency} {Number(selected.recurringEarnings).toFixed(2)}</strong></p><p>Variable earnings <strong>{selected.currency} {Number(selected.variableEarnings).toFixed(2)}</strong></p><p>Gross pay <strong>{selected.currency} {Number(selected.grossPay).toFixed(2)}</strong></p>{selected.statutoryWages != null && <p>Statutory wages (confirm with CA) <strong>{selected.currency} {Number(selected.statutoryWages).toFixed(2)}</strong></p>}<h3>Deductions</h3><p>Loss of pay ({selected.lopDays} days) <strong>{selected.currency} {Number(selected.lopDeduction).toFixed(2)}</strong></p><p>Professional tax <strong>{selected.currency} {Number(selected.professionalTax).toFixed(2)}</strong></p><p>Labour Welfare Fund <strong>{selected.currency} {Number(selected.lwfEmployee).toFixed(2)}</strong></p><p>Recurring deductions <strong>{selected.currency} {Number(selected.recurringDeductions).toFixed(2)}</strong></p><p>Tax withheld <strong>{selected.currency} {Number(selected.taxWithheld).toFixed(2)}</strong></p><p>Other deductions <strong>{selected.currency} {Number(selected.otherDeductions).toFixed(2)}</strong></p>
      {selected.deductionLines?.length > 0 && <><h3>Additional named deductions</h3>{selected.deductionLines.map((line) => <p key={line.id}>{line.name} <strong>{selected.currency} {Number(line.amount).toFixed(2)}</strong></p>)}</>}
    {selected.adjustmentLines?.length > 0 && <><h3>Net pay adjustments</h3>{selected.adjustmentLines.map((line) => <p key={line.id}>{line.name} ({line.lineType.toLowerCase()}{line.originalRunId ? `, original ${new Date(line.originalPeriodYear, line.originalPeriodMonth - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' })}` : ''}) <strong>{selected.currency} {Number(line.impact).toFixed(2)}</strong><small className="cell-detail">{line.reason}</small></p>)}</>}
      {selected.employerContributionLines?.length > 0 && <><h3>Employer contributions (not deducted from your pay)</h3>{selected.employerContributionLines.map((line) => <p key={line.id}>{line.name} <strong>{selected.currency} {Number(line.amount).toFixed(2)}</strong></p>)}</>}
      <h2>Net pay <strong>{selected.currency} {Number(selected.netPay).toFixed(2)}</strong></h2></div>
    <PayslipDownload id={selected.id} /> <button className="text-button" onClick={() => setSelected(null)}>Back to payslips</button>
  </Panel>
  const visibleSlips = showHistory ? historySlips || slips : slips
  return <>
    {slips.length > 0 && <PayslipSummary slips={slips} />}
    <Panel title="My payslips" description="Only the latest paid payslip is shown by default. Superseded versions stay available in payslip history."><button className="secondary" onClick={toggleHistory}>{showHistory ? 'Show latest only' : 'Show payslip history'}</button>{historyError && <p className="feedback error" role="alert">{historyError}</p>}<Table headings={['Pay period','Revision','Status','Gross pay','Net pay','Paid on','Payslip']} empty="No paid payslips are available yet." rows={visibleSlips.map((slip) => ({ id: slip.id, cells: [new Date(slip.periodYear, slip.periodMonth - 1).toLocaleString(undefined, { month: 'long', year: 'numeric' }), slip.revision > 1 ? `Revision ${slip.revision}` : 'Original', statusLabel(slip.runStatus), `${slip.currency} ${Number(slip.grossPay).toFixed(2)}`, `${slip.currency} ${Number(slip.netPay).toFixed(2)}`, slip.paidAt ? auditTime.format(new Date(slip.paidAt)) : '—', <div className="row-actions"><button className="text-button" onClick={() => setSelected(slip)}>View</button><PayslipDownload id={slip.id} /></div>] }))} /></Panel>
    {settlements.length > 0 && <Panel title="Paid full and final settlements" description="Your final settlement payslip remains available during the Company Owner’s configured read-only access period.">
      <Table headings={['Last working day','Status','Final amount','Paid on','Payslip']} empty="No final settlements are available."
        rows={settlements.map((settlement) => ({ id: settlement.id, cells: [formatDate(settlement.lastWorkingDay), settlement.status,
          `${settlement.currency} ${Number(settlement.netAmount).toFixed(2)}`, settlement.paidAt ? auditTime.format(new Date(settlement.paidAt)) : '—',
          <div className="row-actions"><button className="text-button" onClick={() => setSelectedSettlement(settlement)}>View</button>
            <PayslipDownload id={settlement.id} settlement /></div>] }))} />
    </Panel>}
  </>
}

function SecuritySessions({ list, currentAccountId, refresh }) {
  const [workingId, setWorkingId] = useState(null)
  const [error, setError] = useState('')
  async function revoke(accountId) {
    setWorkingId(accountId)
    setError('')
    try {
      await api(`/security/sessions/${accountId}/revoke`, { method: 'POST', body: {} })
      refresh()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setWorkingId(null)
    }
  }
  return <Panel title="Company account sessions" description="Review recent account activity and revoke every active session for a company account. The account holder will need to sign in again.">
    {error && <p className="feedback error" role="alert">{error}</p>}
    <Table headings={['Name','Email','Role','Active sessions','Last active','Action']} empty="No company accounts."
      rows={list.map((item) => ({ id: item.accountId, cells: [item.name, item.email, roleNames[item.role] || item.role, item.activeSessions,
        item.lastActiveAt ? auditTime.format(new Date(item.lastActiveAt)) : 'No active session',
        item.accountId === currentAccountId
          ? <span className="muted">Current account</span>
          : <button className="text-button danger" disabled={!item.activeSessions || workingId === item.accountId}
              onClick={() => revoke(item.accountId)}>{workingId === item.accountId ? 'Revoking…' : 'Revoke sessions'}</button>] }))} />
    <p className="muted">To end your own session, use Sign out. You can revoke sessions for other company accounts.</p>
  </Panel>
}

function OnboardingTemplatesPage({ templates, departments, refresh }) {
  async function remove(templateId) {
    await api(`/onboarding/templates/${templateId}`, { method: 'DELETE' })
    refresh()
  }
  return <>
    <Panel title="Create an onboarding template" description="Templates can target a role and optional department. Matching checklist items are added when a new account is created.">
      <ActionForm className="panel-form" button="Create template" onSuccess={refresh}
        onSave={(body) => api('/onboarding/templates', { method: 'POST', body: { ...body, departmentId: body.departmentId || null } })}>
        <div className="form-grid"><Field label="Template name" name="name" maxLength={120} />
          <Field label="For role"><select name="targetRole"><option value="EMPLOYEE">Employee</option><option value="MANAGER">Manager</option></select></Field>
          <Field label="Department (optional)"><select name="departmentId" defaultValue=""><option value="">All departments</option>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select></Field></div>
      </ActionForm>
    </Panel>
    {!templates.length && <Panel title="No templates yet"><p className="muted">Create a template to reuse role or department checklists.</p></Panel>}
    {templates.map((template) => <Panel key={template.id} title={template.name} description={`${roleNames[template.targetRole]} · ${departments.find((department) => department.id === template.departmentId)?.name || 'All departments'}`}>
      <ActionForm className="panel-form" button="Add checklist item" onSuccess={refresh}
        onSave={(body) => api(`/onboarding/templates/${template.id}/items`, { method: 'POST', body: { ...body, dueAfterDays: Number(body.dueAfterDays) } })}>
        <div className="form-grid"><Field label="Checklist item type"><select name="itemType"><option value="TASK">Task</option><option value="DOCUMENT">Required document</option></select></Field>
          <Field label="Task or document name" name="title" maxLength={160} /><Field label="Responsible role"><select name="assigneeRole"><option value="EMPLOYEE">Employee</option><option value="MANAGER">Reporting manager</option><option value="OWNER">Company Owner</option></select></Field>
          <Field label="Due days after start" name="dueAfterDays" type="number" min="0" max="365" defaultValue="7" /></div>
      <Field label="Instructions" name="description" maxLength={500} required={false} />
      <p className="muted setup-note">Examples: prepare a laptop and work email, grant Git and project-tool access, complete security or policy acknowledgement, schedule team orientation, or collect tax and bank documents. Use “Required document” for a document checklist item.</p>
      </ActionForm>
      <Table headings={['Type','Checklist item','Responsible','Due']} empty="No checklist items yet."
        rows={template.items.map((item) => ({ id: item.id, cells: [item.itemType === 'DOCUMENT' ? 'Document' : 'Task', <>{item.title}<small className="cell-detail">{item.description}</small></>, item.assigneeRole === 'OWNER' ? 'Company Owner' : roleNames[item.assigneeRole], `${item.dueAfterDays} days after start`] }))} />
      <button className="text-button danger" onClick={() => remove(template.id)}>Delete template</button>
    </Panel>)}
  </>
}

function Workspace({ user, onSignOut, onSetupComplete }) {
  const [page, setPage] = useState('overview')
  const [view, setView] = useState(() => user.workspaceViews[0])
  const [requestedDate, setRequestedDate] = useState('')
  const [requestedPayslip, setRequestedPayslip] = useState(null)
  const [error, setError] = useState('')
  const [signingOut, setSigningOut] = useState(false)
  const [menuOpen, setMenuOpen] = useState(false)
  const canSwitchView = user.workspaceViews.length > 1
  const personalView = view === 'EMPLOYEE'
  const canRequestLeave = personalView && ['MANAGER', 'EMPLOYEE'].includes(user.role)
  const adminTools = user.role === 'COMPANY_ADMIN' ? ['leave-types', 'organization', 'leave-policies'] : []
  const workspaceSections = personalView
    ? ['holidays', ...(canRequestLeave ? ['leave'] : []), 'attendance', 'payslips', ...personalSections]
    : [...(sections[user.role] ?? []), ...adminTools]
  const available = ['overview', ...workspaceSections, 'account']

  function navigate(destination) {
    if (menuOpen) document.getElementById('main')?.focus()
    setMenuOpen(false)
    setRequestedDate('')
    setRequestedPayslip(null)
    setPage(destination)
  }

  function openPayslip(notification) {
    setView('EMPLOYEE')
    navigate('payslips')
    setRequestedPayslip(notification)
  }

  function switchWorkspace(event) {
    setView(event.target.value)
    navigate('overview')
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
  if (user.employmentStatus === 'OFFBOARDED') return <div className="former-workspace">
    <Brand /><main className="main" id="main" tabIndex="-1"><header className="page-header"><div><p className="eyebrow">{user.companyName}</p>
      <h1>Read-only payslips</h1><p className="muted">Your company has ended your employment. You can view paid payslips and your paid final settlement during the configured access period.</p></div>
      <button className="secondary" disabled={signingOut} onClick={signOut}>Sign out</button></header>
      {error && <p className="feedback error" role="alert">{error}</p>}
      <Page page="payslips" user={user} navigate={() => {}} onSignOut={onSignOut} requestedDate="" onRequest={() => {}} />
    </main></div>
  if (user.role === 'COMPANY_ADMIN' && !user.companySetupComplete) {
    return <CompanySetup user={user} onSignOut={signOut} onComplete={onSetupComplete} />
  }
  return <div className="workspace">
    <a className="skip-link" href="#main">Skip to content</a>
    <aside className="sidebar">
      <div className="sidebar-top">
        <Brand />
        <button type="button" className="workspace-menu-toggle" aria-expanded={menuOpen} aria-controls="workspace-controls"
          onClick={() => setMenuOpen((open) => !open)}>{menuOpen ? 'Close menu' : 'Menu'} <span aria-hidden="true">{menuOpen ? '×' : '☰'}</span></button>
      </div>
      <div className="workspace-controls" id="workspace-controls" data-open={menuOpen}>
        <nav aria-label="Workspace">{navigationGroups.map(({ label, items }) => {
          const visible = items.filter((item) => available.includes(item))
          return visible.length > 0 && <div className="sidebar-group" role="group" aria-label={label} key={label}>
            <div className="sidebar-group-label" aria-hidden="true">{label}</div>
            {visible.map((item) => <button type="button" key={item} onClick={() => navigate(item)} aria-current={page === item ? 'page' : undefined}>
              <span aria-hidden="true">{routes[item][0]}</span>{routes[item][1]}
            </button>)}
          </div>
        })}</nav>
        <div className="sidebar-bottom">
          {canSwitchView && <div className="workspace-switch">
            <Field label="Workspace view">
              <select value={view} onChange={switchWorkspace}>
                {user.workspaceViews.map((name) => <option key={name} value={name}>{workspaceNames[name]}</option>)}
              </select>
            </Field>
          </div>}
          <div className="sidebar-footer">
            <span className="avatar" aria-hidden="true">{Array.from(user.name)[0]?.toUpperCase()}</span>
            <div><strong>{user.name}</strong><small>{roleNames[user.role]}</small></div>
          </div>
        </div>
      </div>
    </aside>
    <main className="main" id="main" tabIndex="-1">
      <header className="page-header"><div><p className="eyebrow">{user.companyName || 'PLATFORM ADMINISTRATION'}</p>
        <h1>{routes[page][1]}</h1></div>
        <div className="workspace-header-actions">
          {user.role !== 'OWNER' && <PayrollInbox openPayslips={openPayslip} />}
          <button className="secondary" disabled={signingOut} onClick={signOut}>Sign out</button>
        </div>
      </header>
      {error && <p className="feedback error" role="alert">{error}</p>}
      <Page key={`${view}:${page}`} page={page} user={user} navigate={navigate} onSignOut={onSignOut}
        requestedDate={requestedDate} requestedPayslip={requestedPayslip} onRequest={requestOn}
        personalView={personalView} canRequestLeave={canRequestLeave} />
    </main>
  </div>
}

class AppErrorBoundary extends Component {
  state = { failed: false }

  static getDerivedStateFromError() { return { failed: true } }

  componentDidCatch(error, info) {
    console.error('WorkHarbor could not render this screen.', error, info)
  }

  render() {
    if (this.state.failed) return <main className="startup">
      <Brand />
      <p role="alert">WorkHarbor could not load this screen.</p>
      <button className="secondary" onClick={() => window.location.reload()}>Reload WorkHarbor</button>
    </main>
    return this.props.children
  }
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
      else setError('Could not connect to WorkHarbor. Check that the server is running and try again.')
    })
    return () => { active = false }
  }, [attempt])

  if (user === undefined) return <main className="startup">
    <Brand />
    {error ? <><p role="alert">{error}</p><button className="secondary" onClick={() => { setError(''); setAttempt(attempt + 1) }}>Try again</button></>
      : <p role="status">Loading your workspace…</p>}
  </main>
  return user ? <Workspace user={user} onSignOut={onSignOut} onSetupComplete={setUser} /> : <Auth onLogin={setUser} />
}

createRoot(document.getElementById('root')).render(<AppErrorBoundary><App /></AppErrorBoundary>)
