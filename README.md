# WorkHarbor

<img src="frontend/public/workharbor-mark.png" width="72" height="72" alt="WorkHarbor logo" />

WorkHarbor is a multi-company HR, onboarding, and payroll platform. The Company Owner registers a workspace, completes guided setup, and manages recruitment, employees, holidays, and payroll. Employees submit leave to their assigned manager. The separate Platform Owner can see registered companies and account counts.

| Folder | Contents |
| --- | --- |
| [frontend](frontend/) | React workspace and interactive Swagger UI |
| [backend](backend/) | Spring Boot API, Spring Security, and H2/PostgreSQL schema |
| [requirements](requirements/) | Roles, workflows, rules, and acceptance criteria |
| [reference-and-details](reference-and-details/) | Competitor research and product comparison |
| [architecture](architecture/) | HLD, LLD, and the OpenAPI specification |
| [diagrams](diagrams/) | Focused product workflows, role access, lifecycle, leave, payroll scope, and feature tree |
| [deployment-and-setup](deployment-and-setup/) | Local setup, Docker build, free hosting, paid enterprise hosting, and a smoke test |

Start with the [local and hosting guide](deployment-and-setup/README.md). With the application running, open [Swagger UI](http://localhost:8080/swagger.html) or read the [OpenAPI contract](architecture/openapi.yaml).

Start with the [diagram index](diagrams/README.md) for focused workflow diagrams and the current implementation scope.
