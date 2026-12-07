import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'

const base = new URL(process.env.PAYLUME_TEST_URL || 'http://localhost:8080')
const ownerEmail = process.env.PAYLUME_OWNER_EMAIL
const ownerPassword = process.env.PAYLUME_OWNER_PASSWORD
assert(ownerEmail && ownerPassword, 'Set the owner credentials for the disposable test instance.')
const testId = randomUUID().slice(0, 8)
const password = 'PayLume-Smoke-Only-2026'
const email = (role) => `${role}-${testId}@example.test`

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
const register = (session, name) =>
  session('POST', '/register', 201, { company: `Smoke ${name} ${testId}`, name, email: email(name), password })
const add = (session, name, role, managerId) =>
  session('POST', '/people', 201, { name, email: email(name), role, password, managerId })
const owner = client()
const admin = client()
const otherAdmin = client()
const manager = client()
const otherManager = client()
const employee = client()

await owner('GET', '/health', 200)
await owner('GET', '/me', 401)
await owner('POST', '/register', 403, {}, false)
await login(owner, ownerEmail, ownerPassword)
assert.equal((await owner('GET', '/me', 200)).role, 'OWNER')
await register(admin, 'Admin')
await register(otherAdmin, 'OtherAdmin')
await admin('POST', '/register', 409, { company: `Duplicate ${testId}`, name: 'Duplicate', email: email('Admin'), password })
await login(admin, email('Admin'))
await login(otherAdmin, email('OtherAdmin'))
assert.equal((await owner('GET', '/companies', 200)).filter((company) => company.name.endsWith(testId)).length, 2)
await admin('GET', '/companies', 403)
await owner('GET', '/people', 403)

await add(admin, 'Manager', 'MANAGER')
await add(otherAdmin, 'OtherManager', 'MANAGER')
const managerId = (await admin('GET', '/people', 200)).find((person) => person.role === 'MANAGER').id
const otherManagerId = (await otherAdmin('GET', '/people', 200)).find((person) => person.role === 'MANAGER').id
await admin('POST', '/people', 400, { name: 'Invalid', email: email('Invalid'), password, role: 'EMPLOYEE', managerId: otherManagerId })
await admin('POST', '/people', 400, { name: 'Invalid', email: email('Invalid'), password, role: 'OWNER' })
await add(admin, 'Employee', 'EMPLOYEE', managerId)
await login(manager, email('Manager'))
await login(otherManager, email('OtherManager'))
await login(employee, email('Employee'))
assert.equal((await employee('GET', '/me', 200)).managerId, managerId)
await employee('GET', '/people', 403)

await admin('POST', '/holidays', 201, { name: 'Foundation Day', date: '2030-02-10' })
const [holiday] = await employee('GET', '/holidays', 200)
assert.equal(holiday.name, 'Foundation Day')
assert.deepEqual(await otherAdmin('GET', '/holidays', 200), [])
await otherAdmin('DELETE', `/holidays/${holiday.id}`, 404)
await employee('POST', '/holidays', 403, { name: 'No access', date: '2030-02-11' })

const leave = { type: 'ANNUAL', start: '2030-04-10', end: '2030-04-12' }
await employee('POST', '/leave', 201, leave)
await employee('POST', '/leave', 409, leave)
const [request] = await manager('GET', '/reviews', 200)
assert.equal(request.status, 'PENDING')
assert.deepEqual(await otherManager('GET', '/reviews', 200), [])
assert.deepEqual(await admin('GET', '/reviews', 200), [])
await otherManager('PATCH', `/reviews/${request.id}`, 404, { status: 'APPROVED' })
await employee('PATCH', `/reviews/${request.id}`, 403, { status: 'APPROVED' })
await manager('PATCH', `/reviews/${request.id}`, 204, { status: 'APPROVED', note: 'Approved in smoke test' })
await manager('PATCH', `/reviews/${request.id}`, 409, { status: 'REJECTED' })
const [approved] = await employee('GET', '/leave', 200)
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
console.log('Passed owner access, registration, tenant isolation, holiday publishing, both approval paths, passwords, and logout.')
