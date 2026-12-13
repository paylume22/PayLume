# Architecture and API

- [High-level design](HLD.md) covers the system, deployment topology, and trust boundaries.
- [Low-level design](LLD.md) covers components, persistence, authorization, and request transitions.
- [Security and access management](SECURITY.md) explains authentication, company isolation, audit events, and production controls.
- [Swagger UI](http://localhost:8080/swagger.html) lists all controller and session routes from the [generated OpenAPI JSON](http://localhost:8080/v3/api-docs). With Vite and Spring Boot running separately, use [port 5173](http://localhost:5173/swagger.html).
- The [workflow guide](http://localhost:8080/swagger.html?contract=guide) uses the checked-in [OpenAPI contract](openapi.yaml) for detailed examples and business rules. Both Swagger views support requests using the current browser session and automatically fetch a CSRF token before writes.

In Swagger, execute **POST /api/login** with an account for the role you want to inspect. The browser retains the session cookie. Swagger fetches a fresh CSRF token for each write. Use **POST /api/logout** before switching accounts. Swagger and the main application share the session when opened on the same origin.
