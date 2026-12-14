import SwaggerUIBundle from 'swagger-ui-dist/swagger-ui-bundle.js'
import 'swagger-ui-dist/swagger-ui.css'
import spec from '../../architecture/openapi.yaml?url&no-inline'
import './swagger.css'

const showingGuide = new URLSearchParams(window.location.search).get('contract') === 'guide'
document.querySelector(`a[href="${showingGuide ? '/swagger.html?contract=guide' : '/swagger.html'}"]`)
  .setAttribute('aria-current', 'page')
SwaggerUIBundle({
  dom_id: '#swagger-ui',
  url: showingGuide ? spec : '/v3/api-docs',
  validatorUrl: null,
  persistAuthorization: false,
  withCredentials: true,
  docExpansion: 'none',
  requestInterceptor: async (request) => {
    const destination = new URL(request.url, window.location.origin)
    const hasAuthorization = Object.keys(request.headers || {}).some((name) => name.toLowerCase() === 'authorization')
    if (destination.origin === window.location.origin && destination.pathname.startsWith('/api/') &&
        !destination.pathname.startsWith('/api/auth/') && !hasAuthorization &&
        !['GET', 'HEAD', 'OPTIONS'].includes(request.method?.toUpperCase())) {
      const response = await fetch('/api/csrf', { cache: 'no-store' })
      if (!response.ok) throw new Error('Unable to retrieve the session CSRF token.')
      const { header, token } = await response.json()
      request.headers[header] = token
    }
    return request
  },
})
