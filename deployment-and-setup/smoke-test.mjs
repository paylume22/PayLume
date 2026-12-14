import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'

const base = new URL(process.env.WORKHARBOR_TEST_URL || 'http://localhost:8080')
const ownerEmail = process.env.WORKHARBOR_OWNER_EMAIL
const ownerPassword = process.env.WORKHARBOR_OWNER_PASSWORD
assert(ownerEmail && ownerPassword, 'Set the owner credentials for the disposable test instance.')
const testId = randomUUID().slice(0, 8)
const password = 'WorkHarbor-Smoke-Only-2026'
const email = (role) => `${role}-${testId}@${role.toLowerCase()}-${testId}.test`
const today = new Intl.DateTimeFormat('en-CA', { dateStyle: 'short', timeZone: 'Asia/Kolkata' }).format(new Date())
const employeeJob = { startDate: today, jobTitle: 'Analyst', department: 'Operations' }

function client() {
  let cookie = ''
  async function send(path, method, body, headers = {}) {
    const response = await fetch(new URL(`/api${path}`, base), {
      method,
      headers: { ...headers, ...(cookie ? { Cookie: cookie } : {}) },
      body,
    })
    for (const item of response.headers.getSetCookie()) {
      if (item.startsWith('JSESSIONID=')) cookie = item.split(';')[0]
    }
    return response
  }

  return async (method, path, expected, body, useCsrf = true) => {
    const headers = {}
    if (useCsrf && method !== 'GET') {
      const csrfResponse = await send('/csrf', 'GET')
      assert.equal(csrfResponse.status, 200)
      const csrf = await csrfResponse.json()
      headers[csrf.header] = csrf.token
    }
    if (body instanceof URLSearchParams) {
      headers['Content-Type'] = 'application/x-www-form-urlencoded'
    } else if (body !== undefined) {
      headers['Content-Type'] = 'application/json'
      body = JSON.stringify(body)
    }
    const response = await send(path, method, body, headers)
    const payload = await response.text()
    assert.equal(response.status, expected, `${method} ${path} returned ${response.status}: ${payload}`)
    return payload ? JSON.parse(payload) : undefined
  }
}

const login = (session, account, secret = password) =>
  session('POST', '/login', 204, new URLSearchParams({ email: account, password: secret }))
const registerDetails = (name) => ({
  company: `Smoke ${name} ${testId}`, name, email: email(name), password,
  passwordConfirmation: password, termsAccepted: true, privacyAccepted: true,
})
const register = (session, name) => session('POST', '/register', 201, registerDetails(name))
async function add(admin, session, name, role, managerId) {
  const account = await admin('POST', '/people', 201, {
    name, email: email(name), role, managerId, ...(role === 'EMPLOYEE' ? employeeJob : {}),
  })
  const token = new URL(account.setupUrl, base).searchParams.get('reset')
  assert(token, 'Team member creation must return a password setup token.')
  await session('POST', '/password/reset', 204, { token, replacement: password })
  if (role === 'EMPLOYEE') {
    await admin('PATCH', `/people/${account.id}/lifecycle`, 204, { status: 'ACTIVE', effectiveDate: today })
  }
  return account
}
const owner = client()
const admin = client()
const otherAdmin = client()
const manager = client()
const newManager = client()
const otherManager = client()
const employee = client()

await owner('GET', '/health', 200)
await owner('GET', '/me', 401)
await owner('POST', '/register', 403, {}, false)
await login(owner, ownerEmail, ownerPassword)
assert.equal((await owner('GET', '/me', 200)).role, 'OWNER')
await register(admin, 'Admin')
await register(otherAdmin, 'OtherAdmin')
await admin('POST', '/register', 409, { ...registerDetails('Duplicate'), email: email('Admin') })
await login(admin, email('Admin'))
await login(otherAdmin, email('OtherAdmin'))
assert.equal((await owner('GET', '/companies', 200)).filter((company) => company.name.endsWith(testId)).length, 2)
await admin('GET', '/companies', 403)
await owner('GET', '/people', 403)

const { id: managerId } = await add(admin, manager, 'Manager', 'MANAGER')
const { id: newManagerId } = await add(admin, newManager, 'NewManager', 'MANAGER')
const { id: otherManagerId } = await add(otherAdmin, otherManager, 'OtherManager', 'MANAGER')
await admin('POST', '/people', 400, { name: 'Invalid', email: email('Invalid'), role: 'EMPLOYEE', managerId: otherManagerId, ...employeeJob })
await admin('POST', '/people', 400, { name: 'Invalid', email: email('Invalid'), role: 'OWNER' })
await add(admin, employee, 'Employee', 'EMPLOYEE', managerId)
await login(manager, email('Manager'))
await login(newManager, email('NewManager'))
await login(otherManager, email('OtherManager'))
await login(employee, email('Employee'))
assert.equal((await employee('GET', '/me', 200)).managerId, managerId)
await employee('GET', '/people', 403)

const defaultTypes = await employee('GET', '/leave-types', 200)
assert(defaultTypes.some((type) => type.id === 'CASUAL' && type.paid))
assert(defaultTypes.some((type) => type.id === 'UNPAID' && !type.paid))
await employee('POST', '/leave-types', 403, { name: 'Restricted type', paid: false })
await owner('GET', '/leave-types', 403)
await admin('POST', '/leave-types', 201, { name: 'Study leave', paid: false })
await admin('POST', '/leave-types', 409, { name: 'sTuDy LEAVE', paid: true })
await admin('POST', '/leave-types', 409, { name: 'Casual leave', paid: true })
const study = (await employee('GET', '/leave-types', 200)).find((type) => type.name === 'Study leave')
assert(study && !study.paid && !study.builtIn)
assert(!(await otherManager('GET', '/leave-types', 200)).some((type) => type.id === study.id))
await otherManager('POST', '/leave', 400, { type: study.id, start: '2030-04-13', end: '2030-04-13' })

await admin('POST', '/holidays', 201, { name: 'Foundation Day', date: '2030-02-10' })
const [holiday] = await employee('GET', '/holidays', 200)
assert.equal(holiday.name, 'Foundation Day')
assert.deepEqual(await otherAdmin('GET', '/holidays', 200), [])
await otherAdmin('DELETE', `/holidays/${holiday.id}`, 404)
await employee('POST', '/holidays', 403, { name: 'No access', date: '2030-02-11' })
await employee('PATCH', `/holidays/${holiday.id}`, 403, { name: 'No access', date: '2030-02-11' })
await otherAdmin('PATCH', `/holidays/${holiday.id}`, 404, { name: 'Out of scope', date: '2030-02-11' })
await admin('POST', '/holidays', 201, { name: 'Another holiday', date: '2030-02-12' })
await admin('PATCH', `/holidays/${holiday.id}`, 409, { name: 'Date collision', date: '2030-02-12' })
await admin('PATCH', `/holidays/${holiday.id}`, 204, { name: 'Updated Foundation Day', date: '2030-02-11' })
assert.equal((await employee('GET', '/holidays', 200))[0].name, 'Updated Foundation Day')

const leave = { type: 'ANNUAL', start: '2030-04-10', end: '2030-04-12' }
await admin('POST', '/leave-policies', 204, {
  leaveTypeId: 'ANNUAL', annualAllowance: 24, monthlyAccrual: 4, carryoverLimit: 0, effectiveOn: today,
})
await employee('POST', '/leave', 201, leave)
await employee('POST', '/leave', 409, leave)
const [request] = await manager('GET', '/reviews', 200)
assert.equal(request.status, 'PENDING')
const employeeId = (await employee('GET', '/me', 200)).id
await otherAdmin('PATCH', `/people/${employeeId}/manager`, 404, { managerId: otherManagerId })
await admin('PATCH', `/people/${employeeId}/manager`, 400, { managerId: otherManagerId })
await manager('PATCH', `/people/${employeeId}/manager`, 403, { managerId: newManagerId })
await admin('PATCH', `/people/${employeeId}/manager`, 204, { managerId: newManagerId })
await admin('PATCH', `/people/${employeeId}/manager`, 204, { managerId: newManagerId })
assert.equal((await employee('GET', '/me', 200)).managerId, newManagerId)
assert.deepEqual(await newManager('GET', '/reviews', 200), [])
await employee('POST', '/leave', 201, { type: study.id, start: '2030-04-13', end: '2030-04-13' })
const [studyRequest] = await newManager('GET', '/reviews', 200)
assert.equal(studyRequest.start, '2030-04-13')
assert.equal(studyRequest.type, study.id)
assert.equal(studyRequest.typeName, 'Study leave')
assert.equal(studyRequest.paid, false)
await employee('POST', '/leave', 201, { type: 'UNPAID', start: '2030-04-14', end: '2030-04-14' })
assert((await employee('GET', '/leave', 200)).some((item) => item.type === 'UNPAID' && !item.paid))
assert.equal((await manager('GET', '/reviews', 200))[0].id, request.id)
assert.deepEqual(await otherManager('GET', '/reviews', 200), [])
assert.deepEqual(await admin('GET', '/reviews', 200), [])
await otherManager('PATCH', `/reviews/${request.id}`, 404, { status: 'APPROVED' })
await employee('PATCH', `/reviews/${request.id}`, 403, { status: 'APPROVED' })
await manager('PATCH', `/reviews/${request.id}`, 204, { status: 'APPROVED', note: 'Approved in smoke test' })
await manager('PATCH', `/reviews/${request.id}`, 409, { status: 'REJECTED' })
const approved = (await employee('GET', '/leave', 200)).find((item) => item.id === request.id)
assert.equal(approved.status, 'APPROVED')
assert.equal(approved.reviewNote, 'Approved in smoke test')

await manager('POST', '/leave', 201, { ...leave, type: 'PERSONAL' })
const [managerRequest] = await admin('GET', '/reviews', 200)
await admin('PATCH', `/reviews/${managerRequest.id}`, 204, { status: 'REJECTED' })
assert.equal((await manager('GET', '/leave', 200))[0].status, 'REJECTED')
await employee('POST', '/password', 204, { current: password, replacement: `${password}-new` })
await employee('GET', '/me', 401)
await login(employee, email('Employee'), `${password}-new`)
await employee('POST', '/logout', 204)
await employee('GET', '/me', 401)
await manager('GET', '/audit', 403)
await owner('GET', '/audit', 403)
const events = await admin('GET', '/audit', 200)
assert.equal(events.filter((event) => event.action === 'MANAGER_CHANGED').length, 1)
assert.equal(events.filter((event) => event.action === 'HOLIDAY_UPDATED').length, 1)
assert.equal(events.filter((event) => event.action === 'LEAVE_TYPE_ADDED').length, 1)
assert(events.some((event) => event.action === 'HOLIDAY_UPDATED' && event.targetLabel === 'Updated Foundation Day'))
assert(!events.some((event) => Object.hasOwn(event, 'reviewNote') || JSON.stringify(event).includes(password)))
assert(!(await otherAdmin('GET', '/audit', 200)).some((event) => event.targetId === employeeId || event.targetId === holiday.id))
console.log('Passed role and tenant isolation, holiday edits, manager reassignment, paid and unpaid leave types, approvals, audit history, passwords, and logout.')
