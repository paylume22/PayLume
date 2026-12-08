# PayLume HR

PayLume HR is a multi-company leave and people platform. The Company Owner registers a workspace, completes guided setup, and manages staff, reporting assignments, holidays, and the company audit log. Employees submit leave to their assigned manager. The separate Platform Owner can see registered companies and account counts.

| Folder | Contents |
| --- | --- |
| [frontend](frontend/) | React workspace and interactive Swagger UI |
| [backend](backend/) | Spring Boot API, Spring Security, and H2/PostgreSQL schema |
| [requirements](requirements/) | Roles, workflows, rules, and acceptance criteria |
| [reference-and-details](reference-and-details/) | Competitor research and product comparison |
| [architecture](architecture/) | HLD, LLD, and the OpenAPI specification |
| [diagrams](diagrams/) | Product feature map and project capability tree |
| [deployment-and-setup](deployment-and-setup/) | Local setup, Docker build, free hosting, paid enterprise hosting, and a smoke test |

Start with the [local and hosting guide](deployment-and-setup/README.md). With the application running, open [Swagger UI](http://localhost:8080/swagger.html) or read the [OpenAPI contract](architecture/openapi.yaml).

See the [PayLume role diagrams and feature tree](diagrams/paylume-feature-tree.md) for the registration flow, separate role-permission diagrams, and current product scope.
