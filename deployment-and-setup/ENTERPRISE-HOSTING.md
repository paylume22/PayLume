# Paid enterprise hosting

Provider documentation checked December 7, 2026. These deployments run the existing WorkHarbor container. Complete the application and operational launch criteria below before migrating real employee data. Cloud plans provide infrastructure features such as private networking and failover. WorkHarbor’s authentication, authorization, and data lifecycle still need to meet each customer's requirements.

## Compare the options

| Option | Best fit | Budget for |
| --- | --- | --- |
| [Paid Render + Render PostgreSQL](#paid-render--render-postgresql) | A small team operating one managed application | Workspace tier, compute, database and storage, optional standby, and outbound usage |
| [DigitalOcean App Platform + Managed PostgreSQL](#digitalocean-app-platform--managed-postgresql) | A managed app platform with a straightforward operations model | Paid app components, registry, database nodes and storage, and outbound usage |
| [AWS ECS Fargate + Amazon RDS](#aws-ecs-fargate--amazon-rds-for-postgresql) | Customers already using AWS IAM, VPC, and controls | Fargate tasks, ALB and WAF, registry, RDS Multi-AZ, backup storage, networking, secrets, and logs |
| [Google Cloud Run + Cloud SQL](#google-cloud-run--cloud-sql-for-postgresql) | Teams already operating on Google Cloud | Cloud Run, Cloud SQL HA, registry, networking, secrets, logs, and any load balancer |
| [Azure Container Apps + PostgreSQL Flexible Server](#azure-container-apps--postgresql-flexible-server) | Teams using Azure networking and Microsoft Entra | Container Apps, registry, PostgreSQL HA, Key Vault, logs, and any edge or network services |

Estimate staging and production separately. Include minimum replicas, PostgreSQL standby nodes, database storage growth, backup retention, egress, load balancers, monitoring, and vendor support. Check availability and contractual SLA coverage for the exact regions and services you choose. [Render pricing](https://render.com/pricing) · [DigitalOcean App Platform pricing](https://docs.digitalocean.com/products/app-platform/details/pricing/) · [AWS Pricing Calculator](https://calculator.aws/) · [Google Cloud Pricing Calculator](https://cloud.google.com/products/calculator) · [Azure Pricing Calculator](https://azure.microsoft.com/pricing/calculator/)

## Common setup and launch criteria

1. Set up separate staging and production environments, secrets, and databases. Build the same versioned image from the repository root for both, using `deployment-and-setup/Dockerfile`. Promote by digest after staging passes. Keep the React app, API, and Swagger on the same HTTPS origin.
2. Use managed PostgreSQL with private connectivity where available, TLS verification, encrypted storage, and a dedicated database role. Use the provider’s hostname and trust chain. Configure `DATABASE_JDBC_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, and `SESSION_COOKIE_SECURE=true`. Keep secrets in the provider’s secret manager. Set `WORKHARBOR_OWNER_EMAIL` and `WORKHARBOR_OWNER_PASSWORD` only for bootstrap, verify owner sign-in, then remove them.
3. Move schema changes to a versioned migration tool and use a separate migration identity before running replicas or changing schemas in production. The existing startup SQL creates the initial schema. Decide how to roll back application revisions and handle incompatible database changes.
4. Implement and test shared sessions before running multiple app replicas. WorkHarbor currently stores Spring Security sessions in one JVM. A Redis-backed Spring Session store is one implementation path. Until that work is complete, use a single replica for staging and plan for sign-in after restarts.
5. Add owner and admin MFA or SSO, account recovery and offboarding, and registration and login abuse controls. Extend the [company audit log](../architecture/SECURITY.md#audit-history) with security events and retention controls required by your customers. Restrict production Swagger access where required. Define retention and deletion for leave records and confirm who may access support and logs.
6. Define uptime and recovery targets. Enable monitoring and alerts, run load tests, rehearse a backup restore and database failover, and test cross-company access on a disposable environment. Use `/api/health` as an HTTP liveness check and monitor database connectivity and sign-in separately. Use synthetic records for end-to-end checks.

[Current high-level design](../architecture/HLD.md) · [WorkHarbor configuration](README.md) · [pgJDBC TLS settings](https://jdbc.postgresql.org/documentation/use/)

## Paid Render + Render PostgreSQL

1. Create separate staging and production services. Choose a paid workspace tier if you need team access, support, or contractual features.
2. Create paid Render Postgres in each service’s region. If the uptime target calls for it, choose eligible compute for HA, enable the standby, and set the recovery window. Restrict external database access.
3. Create a **Web Service** with Docker runtime. Connect `main` or the designated release branch, choose paid compute, set repo-root context and `deployment-and-setup/Dockerfile`, and configure `/api/health`. The repository’s free Blueprint can continue to serve a separate pilot.
4. Add the shared environment settings and provider-supported database connection details. Use same-region connectivity and verify the database TLS and hostname behavior from the deployed app. Choose a trusted endpoint that meets your encryption requirements.
5. Configure the custom domain, monitor app and database usage, and verify backup restoration and failover in staging. Increase replicas only after shared sessions and migrations are ready.

[Render Docker](https://render.com/docs/docker) · [Create and connect to Render Postgres](https://render.com/docs/postgresql-creating-connecting) · [Database HA](https://render.com/docs/postgresql-high-availability) · [Service scaling](https://render.com/docs/scaling)

## DigitalOcean App Platform + Managed PostgreSQL

1. Create a DigitalOcean project and choose a region supporting App Platform and Managed PostgreSQL. Create a paid database cluster and select standby capacity based on your recovery target.
2. Push a versioned image built from the repository Dockerfile to a private registry supported by App Platform. Select the image and release tag or digest when creating the app.
3. Choose a paid web service component. Set HTTP port `8080`, route `/`, and set the health check to `/api/health`.
4. Attach or authorize the app as a database trusted source. Choose the appropriate database network connection, install the provider CA when required, and set the JDBC URL and encrypted environment secrets. Test hostname verification from the component.
5. Assign your domain, enable monitoring, and run restore and failover exercises. Scale the component after session sharing is implemented and load-tested.

[Deploy container images](https://docs.digitalocean.com/products/app-platform/how-to/deploy-from-container-images/) · [App configuration](https://docs.digitalocean.com/products/app-platform/reference/app-spec/) · [PostgreSQL connection details](https://docs.digitalocean.com/products/databases/postgresql/how-to/connect/)

## AWS ECS Fargate + Amazon RDS for PostgreSQL

1. Create a VPC spanning at least two Availability Zones with public subnets for the HTTPS Application Load Balancer and private subnets for the ECS tasks and RDS. Allow port 8080 from the load balancer to the tasks and port 5432 from the tasks to the database using security groups.
2. Provision an encrypted private Amazon RDS for PostgreSQL instance with Multi-AZ and automated backups. Create a dedicated role and obtain the RDS CA bundle. Build the JDBC URL with `sslmode=verify-full` and a trusted RDS certificate chain.
3. Build and push the WorkHarbor image to a private ECR repository. Create a Fargate task definition with container port `8080`, CloudWatch logging, and a task execution role scoped to the required image and secrets. Reference the database credentials and owner bootstrap password from Secrets Manager.
4. Deploy an ECS service to private subnets. Provide the required access to ECR, Secrets Manager, and CloudWatch through VPC endpoints or managed outbound connectivity. Configure the load balancer with an IP target group, `/api/health`, a certificate from ACM, and an HTTPS listener.
5. Point your domain to the load balancer. Run staging checks, test database failover, and configure alarms. Add multiple ECS tasks and scaling once the app is ready for shared sessions and versioned migrations.

[ECS load balancing](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/service-load-balancing.html) · [RDS PostgreSQL TLS](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/PostgreSQL.Concepts.General.SSL.html) · [RDS Multi-AZ](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/Concepts.MultiAZSingleStandby.html)

## Google Cloud Run + Cloud SQL for PostgreSQL

1. Create separate Google Cloud environments and enable Cloud Run, Artifact Registry, Cloud SQL, and Secret Manager. Create a same-region Cloud SQL PostgreSQL instance with regional HA, automated backups, and point-in-time recovery. Provision private IP connectivity.
2. Publish the versioned `linux/amd64` image to Artifact Registry. Deploy Cloud Run using a dedicated runtime service account with access only to its required secrets.
3. Configure Cloud Run Direct VPC egress to the VPC that reaches Cloud SQL. With the current image, use a PostgreSQL TCP connection over private IP and configure a provider-supported TLS verification setup using the Cloud SQL CA and matching server name. A Cloud SQL Java connector requires adding and configuring that dependency before deployment.
4. Deploy using port `8080` and set runtime memory, concurrency, and minimum instances based on load tests and startup latency. Use Secret Manager references. If using an external load balancer for a company domain, configure ingress so it matches that route.
5. Verify TLS connectivity, configure Cloud Monitoring and alerting, then rehearse restore, failover, and application revision rollback in staging. Raise instance limits after shared sessions and versioned migrations are in place.

[Cloud Run image deployment](https://cloud.google.com/run/docs/deploying) · [Connect Cloud Run to Cloud SQL](https://cloud.google.com/sql/docs/postgres/connect-run) · [Cloud SQL TLS configuration](https://cloud.google.com/sql/docs/postgres/configure-ssl-instance) · [Service secrets](https://cloud.google.com/run/docs/configuring/services/secrets)

## Azure Container Apps + PostgreSQL Flexible Server

1. Create separate staging and production resource groups. Create a VNet-integrated Container Apps environment. Provision PostgreSQL Flexible Server with private connectivity and private DNS, zone-redundant HA where supported, and an appropriate backup window.
2. Build and push a versioned image to Azure Container Registry. Give a managed identity pull access to the registry, and give the app’s runtime identity access to the relevant Key Vault secrets.
3. Deploy a Container App from the image. Set ingress to the required public or internal route, target port `8080`, and add `/api/health` probes with startup tolerance. Where appropriate, configure a custom domain and certificate.
4. Add environment variables and Key Vault-backed secrets. Confirm the private PostgreSQL hostname resolves and that the JDBC connection validates the server certificate. Start with one replica until shared sessions and versioned migrations are ready.
5. Enable Azure Monitor alerts and exercise database restore and failover in staging. Scale or change the workload profile using measurements from the staging load test.

[Container Apps image pull identity](https://learn.microsoft.com/azure/container-apps/managed-identity-image-pull) · [Azure PostgreSQL private networking](https://learn.microsoft.com/azure/postgresql/network/concepts-networking-private) · [PostgreSQL HA](https://learn.microsoft.com/azure/postgresql/high-availability/concepts-high-availability) · [Container Apps secrets](https://learn.microsoft.com/azure/container-apps/manage-secrets)
