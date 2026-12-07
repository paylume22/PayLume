# Architecture and API

- [High-level design](HLD.md) covers the system, deployment topology, and trust boundaries.
- [Low-level design](LLD.md) covers components, persistence, authorization, and request transitions.
- [Security and access management](SECURITY.md) explains authentication, company isolation, audit events, and production controls.
- [OpenAPI 3.0 contract](openapi.yaml) documents the public API.
- [Swagger UI](http://localhost:8080/swagger.html) runs locally once the packaged application is started. With Vite and Spring Boot running separately, use [port 5173](http://localhost:5173/swagger.html).

In Swagger, execute **POST /api/login** with an account for the role you want to inspect. The browser retains the session cookie. Swagger fetches a fresh CSRF token for each write. Use **POST /api/logout** before switching accounts. Swagger and the main application share the session when opened on the same origin.
