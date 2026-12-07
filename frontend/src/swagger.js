import SwaggerUIBundle from 'swagger-ui-dist/swagger-ui-bundle.js'
import 'swagger-ui-dist/swagger-ui.css'
import spec from '../../architecture/openapi.yaml?url&no-inline'

SwaggerUIBundle({
  dom_id: '#swagger-ui',
  url: spec,
  validatorUrl: null,
  persistAuthorization: false,
  withCredentials: true,
  requestInterceptor: async (request) => {
    const destination = new URL(request.url, window.location.origin)
    if (destination.origin === window.location.origin && destination.pathname.startsWith('/api/') &&
        !['GET', 'HEAD', 'OPTIONS'].includes(request.method?.toUpperCase())) {
      const response = await fetch('/api/csrf', { cache: 'no-store' })
      if (!response.ok) throw new Error('Unable to retrieve the session CSRF token.')
      const { header, token } = await response.json()
      request.headers[header] = token
    }
    return request
  },
})
