import { useState } from 'react'
import { api } from './api.js'
import { ActionForm, Field, Panel, SetupLinkCard, Table } from './components.jsx'

const stages = {
  APPLIED: ['Applied', 'recruitment-neutral'],
  SHORTLISTED: ['Shortlisted', 'pending'],
  INTERVIEW_SCHEDULED: ['Interview scheduled', 'pending'],
  OFFERED: ['Offer recorded', 'approved'],
  HIRED: ['Onboarding started', 'approved'],
  REJECTED: ['Rejected', 'rejected'],
}
const interviewTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })

function localDateTime(value) {
  if (!value) return ''
  const date = new Date(value)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}

export default function RecruitmentPage({ candidates, people, departments, salaryCurrency = 'INR', refresh, openPeople }) {
  const [filter, setFilter] = useState('')
  const [query, setQuery] = useState('')
  const [selected, setSelected] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [setupLink, setSetupLink] = useState(null)
  const search = query.trim().toLowerCase()
  const visible = candidates.filter((item) => (!filter || filter === item.stage)
    && (!search || [item.fullName, item.position, item.email].some((value) => value.toLowerCase().includes(search))))
  const managers = people.filter((item) => item.role === 'MANAGER' && item.employmentStatus === 'ACTIVE')

  function openForm(item, form) {
    setSelected({ item, form })
    setError('')
  }

  async function changeStage(item, action) {
    if (action === 'REJECT' && !window.confirm(`Mark ${item.fullName} as rejected?`)) return
    setBusy(true)
    setError('')
    try {
      await api(`/recruitment/${item.id}/stage`, { method: 'PATCH', body: { action } })
      setSelected(null)
      refresh()
    } catch (failure) {
      setError(failure.message)
      if (failure.status === 409) refresh()
    } finally {
      setBusy(false)
    }
  }

  const item = selected?.item
  return <>
    <Panel title="Add a candidate">
      <ActionForm className="panel-form" button="Add candidate" onSuccess={refresh}
        onSave={(body) => api('/recruitment', { method: 'POST', body })}>
        <div className="form-grid three">
          <Field label="Full name" name="fullName" maxLength={120} />
          <Field label="Email address" name="email" type="email" maxLength={254} />
          <Field label="Position" name="position" maxLength={120} />
        </div>
      </ActionForm>
    </Panel>

    {selected?.form === 'interview' && <Panel title={`Schedule an interview for ${item.fullName}`}>
      <ActionForm className="panel-form" key={item.id} button="Save interview" onSuccess={() => { setSelected(null); refresh() }}
        onSave={({ interviewAt, location }) => api(`/recruitment/${item.id}/interview`, {
          method: 'PUT', body: { interviewAt: new Date(interviewAt).toISOString(), location },
        })}>
        <div className="form-grid">
          <Field label="Interview date and time (local)" name="interviewAt" type="datetime-local"
            min={localDateTime(new Date())} defaultValue={localDateTime(item.interviewAt)} autoFocus />
          <Field label="Location or meeting link" name="location" maxLength={300} defaultValue={item.interviewLocation || ''} />
        </div>
        <button className="text-button" type="button" onClick={() => setSelected(null)}>Cancel</button>
      </ActionForm>
    </Panel>}

    {selected?.form === 'hire' && <Panel title={`Start onboarding for ${item.fullName}`}
      description={`The employee account will use ${item.email} and the position ${item.position}. Add starting salary to generate the offer letter; share the account setup link after recording acceptance.`}>
      <ActionForm className="panel-form" key={item.id} button="Add employee to onboarding"
        onSuccess={(result) => { setSetupLink(result); setSelected(null); refresh() }}
        onSave={(body) => api(`/recruitment/${item.id}/hire`, { method: 'POST', body: {
          ...body,
          monthlySalary: body.monthlySalary ? Number(body.monthlySalary) : null,
          salaryCurrency: body.monthlySalary ? salaryCurrency : null,
        } })}>
        <div className="form-grid three">
          <Field label="Start date" name="startDate" type="date" autoFocus />
          {departments.length ? <Field label="Department"><select name="departmentId" required defaultValue="">
            <option value="" disabled>Select a department</option>
            {departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}
          </select></Field> : <Field label="Department" name="department" maxLength={120} />}
          <Field label="Reporting manager"><select name="managerId" defaultValue="">
            <option value="">Company Owner</option>
            {managers.map((manager) => <option key={manager.id} value={manager.id}>{manager.name} ({manager.email})</option>)}
          </select></Field>
          <Field label={`Starting monthly salary (${salaryCurrency}) · Optional`} name="monthlySalary" type="number" min="0.01" step="0.01" placeholder="e.g. 45000.00" />
        </div>
        <p className="muted">If salary is not ready, add it from the employee record before issuing an offer.</p>
        <button className="text-button" type="button" onClick={() => setSelected(null)}>Cancel</button>
      </ActionForm>
    </Panel>}

    {setupLink && <Panel title="Employee onboarding started">
      <div className="panel-form">
        <SetupLinkCard url={setupLink.setupUrl} email={setupLink.email} offerLetterDocumentId={setupLink.offerLetterDocumentId} />
        {!setupLink.setupUrl && !setupLink.offerLetterDocumentId && <p className="feedback success" role="status">Employee record created. Add a starting salary and generate the offer from People, then record acceptance to create the setup link.</p>}
        {setupLink.offerLetterDocumentId && !setupLink.setupUrl && <p className="muted">Record acceptance from the employee record to generate their account setup link.</p>}
        <button className="secondary" onClick={openPeople}>Open People</button>
      </div>
    </Panel>}

    <Panel title="Candidates and interviews">
      <div className="panel-form form-grid recruitment-filters">
        <Field label="Search candidates"><input type="search" value={query} onChange={(event) => setQuery(event.target.value)} /></Field>
        <Field label="Stage"><select value={filter} onChange={(event) => setFilter(event.target.value)}>
          <option value="">All stages</option>
          {Object.entries(stages).map(([value, [label]]) => <option value={value} key={value}>{label}</option>)}
        </select></Field>
      </div>
      {error && <p className="feedback error panel-inset" role="alert">{error}</p>}
      <Table headings={['Candidate', 'Position', 'Stage', 'Interview', 'Action']} empty="No candidates match this view."
        rows={visible.map((candidate) => {
          const [stage, style] = stages[candidate.stage]
          return { id: candidate.id, cells: [
            <><strong>{candidate.fullName}</strong><small className="cell-detail">{candidate.email}</small></>,
            candidate.position, <span className={`badge ${style}`}>{stage}</span>,
            candidate.interviewAt ? <>{interviewTime.format(new Date(candidate.interviewAt))}
              <small className="cell-detail">{candidate.interviewLocation}</small></> : '—',
            <div className="row-actions">
              {candidate.stage === 'APPLIED' && <button className="text-button" disabled={busy}
                onClick={() => changeStage(candidate, 'SHORTLIST')}>Shortlist</button>}
              {['SHORTLISTED', 'INTERVIEW_SCHEDULED'].includes(candidate.stage) &&
                <button className="text-button" disabled={busy} onClick={() => openForm(candidate, 'interview')}>
                  {candidate.stage === 'SHORTLISTED' ? 'Schedule interview' : 'Reschedule'}
                </button>}
              {candidate.stage === 'INTERVIEW_SCHEDULED' && <button className="text-button" disabled={busy}
                onClick={() => changeStage(candidate, 'RECORD_OFFER')}>Record offer</button>}
              {candidate.stage === 'OFFERED' && <button className="text-button" disabled={busy}
                onClick={() => openForm(candidate, 'hire')}>Start onboarding</button>}
              {candidate.stage === 'HIRED' && <button className="text-button" onClick={openPeople}>Open People</button>}
              {!['HIRED', 'REJECTED'].includes(candidate.stage) && <button className="text-button danger" disabled={busy}
                onClick={() => changeStage(candidate, 'REJECT')}>Reject</button>}
            </div>,
          ] }
        })} />
    </Panel>
  </>
}
