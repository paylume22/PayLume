export async function api(path, { method = 'GET', body } = {}) {
  const headers = {}
  if (method !== 'GET') {
    const csrf = await fetch('/api/csrf', { cache: 'no-store' })
    if (!csrf.ok) throw new Error('Could not connect. Try again.')
    const { header, token } = await csrf.json()
    headers[header] = token
  }
  if (body instanceof URLSearchParams) {
    headers['Content-Type'] = 'application/x-www-form-urlencoded'
  } else if (body instanceof FormData) {
    // Let the browser set the multipart boundary.
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    body = JSON.stringify(body)
  }

  const response = await fetch(`/api${path}`, { method, headers, body, cache: 'no-store' })
  if (!response.ok) {
    const details = await response.json().catch(() => ({}))
    const message = details.message || {
      401: path === '/login' ? 'Check your email and password.' : 'Your session ended. Sign in again.',
      403: 'Access denied or session expired. Refresh and try again.',
      428: 'Complete multi-factor authentication to continue.',
    }[response.status] || 'Could not complete the request. Try again.'
    const error = new Error(message)
    error.status = response.status
    throw error
  }
  if (response.status === 204) return
  const payload = await response.text()
  return payload ? JSON.parse(payload) : undefined
}
