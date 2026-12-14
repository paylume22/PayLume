# Free and free-allowance hosting

Provider documentation checked December 7, 2026. These options are for demos and pilots using test data. Free allowances, eligibility, and available regions can change. Cloud Run and Azure Container Apps require a billing-enabled account and can generate charges. See the [paid enterprise guide](ENTERPRISE-HOSTING.md) for a customer rollout.

## Choose a route

| Option | Cost model | Main trade-off |
| --- | --- | --- |
| [Render + Neon](#render--neon) | Free application instance and free database plan | Web service sleeps after 15 minutes idle |
| [Koyeb + Neon](#koyeb--neon) | Free application instance and free database plan | 512 MB RAM, limited regions, and scale-to-zero after one hour idle |
| [Railway + Neon](#railway--neon) | Recurring usage allowance on Free plan | CPU, memory and egress draw from the same allowance |
| [Google Cloud Run + Neon](#google-cloud-run--neon) | Metered platform with recurring free allowances | Billing account required. Builds, registry storage, logs and egress can add costs |
| [Azure Container Apps + Neon](#azure-container-apps--neon) | Consumption environment with recurring free grants | Azure subscription required. Registry and observability charges are separate |
| [Oracle Cloud Always Free VM](#oracle-cloud-always-free-vm) | Eligible VM, storage, and usage within Always Free allowances | Regional capacity, possible idle reclamation, and responsibility for server upkeep |
| [Existing server or private lab](#existing-server-or-private-lab) | No cloud hosting fee when using equipment you already operate | Your network, power, backups, and server availability determine uptime |

[Render free tier](https://render.com/docs/free) · [Koyeb instances](https://www.koyeb.com/docs/reference/instances) · [Railway Free plan](https://docs.railway.com/pricing/free-plan) · [Cloud Run pricing](https://cloud.google.com/run/pricing) · [Azure billing](https://learn.microsoft.com/azure/container-apps/billing) · [OCI Always Free resources](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm)

## Prepare the application and database

1. Make the repository available to the chosen provider. Use the repository root as the build context and `deployment-and-setup/Dockerfile` as the Dockerfile. One image serves the React UI, Spring Boot API, and Swagger UI over the same origin.
2. Create a free Neon project near the application region. In **Connect**, select a direct connection and collect the host, database name, database role, and password.
3. Add the following settings through your provider’s environment or secret manager. The JDBC URL uses Java's trust store to verify the database server. The app initializes its tables at startup.

| Setting | Value |
| --- | --- |
| `DATABASE_JDBC_URL` | `jdbc:postgresql://<host>/<database>?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` |
| `DATABASE_USER` | Database role from the provider |
| `DATABASE_PASSWORD` | Database password, stored as a secret |
| `WORKHARBOR_OWNER_EMAIL` | Your email for the first startup |
| `WORKHARBOR_OWNER_PASSWORD` | Unique first owner password, stored as a secret |
| `SESSION_COOKIE_SECURE` | `true` for deployments reached over HTTPS |
| `PORT` | Let the host supply it when supported. Otherwise use `8080`. |

Neon can be replaced with a free Supabase project. In Supabase **Connect**, choose **Session pooler** on port 5432 when your application host needs IPv4. Use the pooler's full username and hostname, enforce `sslmode=verify-full`, and use the provider's root certificate via `sslrootcert` if it is needed to establish trust. Supabase may pause inactive free projects. [Neon pricing](https://neon.com/pricing) · [Supabase database connections](https://supabase.com/docs/guides/database/connecting-to-postgres) · [Supabase project pausing](https://supabase.com/docs/guides/platform/free-project-pausing) · [pgJDBC TLS](https://jdbc.postgresql.org/documentation/use/)

## Render + Neon

The repository Blueprint uses the existing service name and legacy owner variable names for upgrades. Enter the owner credentials under the names shown in Render.

1. Create a Neon project and prepare the settings above.
2. In Render, choose **New → Blueprint**, connect the Git repository, select `main`, and use the root `render.yaml`. It declares a free web service, the Dockerfile and its context, and the health check.
3. Enter the database and first-owner settings at the Blueprint prompt. Deploy and open the assigned `onrender.com` HTTPS URL.
4. Verify the pilot using the [checks below](#verify-each-deployment). Track the free hours, build minutes, and bandwidth in Render. Use the external PostgreSQL database for durable records.

[Blueprint configuration](https://render.com/docs/blueprint-spec) · [Free service limits](https://render.com/docs/free)

## Koyeb + Neon

1. Create a Neon project in a suitable region. In Koyeb, choose **Create Web Service**, connect GitHub, and select the repository and `main`.
2. Choose the **Dockerfile** builder. Keep the work directory at the repository root and override the Dockerfile location with `deployment-and-setup/Dockerfile`.
3. Select the **Free** instance in an eligible region. Expose HTTP port `8080` at route `/`. Set `PORT=8080` and configure an HTTP health check at `/api/health`. Add the database and first-owner settings.
4. Deploy, open the service’s HTTPS URL, and run the [pilot checks](#verify-each-deployment). If availability matters, test the experience after the service scales to zero.

[Git deployment](https://www.koyeb.com/docs/build-and-deploy/deploy-with-git) · [Dockerfile configuration](https://www.koyeb.com/docs/build-and-deploy/build-from-git) · [Health checks](https://www.koyeb.com/docs/run-and-scale/health-checks)

## Railway + Neon

1. Confirm that the workspace can use the **Free** plan and reach your external PostgreSQL host. Limited trials can restrict outbound connections. Check the active monthly allowance in the workspace.
2. Create a project from the GitHub repo and choose `main`. Keep the service root at the repository root. In **Variables**, set `RAILWAY_DOCKERFILE_PATH=deployment-and-setup/Dockerfile` and add the database and first-owner settings.
3. Set the deployment health check to `/api/health`. Allow Spring Boot to use Railway’s injected `PORT`.
4. Under **Networking**, generate a public domain. If you set a custom target port, match it to Spring Boot’s listening port. Deploy, run the [pilot checks](#verify-each-deployment), and monitor CPU, memory, and egress usage.

[Free plan and trial](https://docs.railway.com/pricing/free-plan) · [Variables reference](https://docs.railway.com/variables/reference) · [Health checks](https://docs.railway.com/deployments/healthchecks)

## Google Cloud Run + Neon

1. Create a billing-enabled Google Cloud project in a region near Neon. Enable Cloud Run, Artifact Registry, and Secret Manager. Configure a budget and check which resources it covers. A budget configured for alerts alone does not cap spending.
2. Create a Docker repository in Artifact Registry. Authenticate Docker with `gcloud auth configure-docker <region>-docker.pkg.dev`. From the project root, build and push an image using the commands below.
3. In Cloud Run, deploy a **Service** from that image. Set container port `8080`, request-based billing, zero minimum instances, and a maximum of one instance for the pilot. Select enough memory for JVM startup and test it. Permit public invocation if using the app’s own company registration and sign-in.
4. Add environment settings and reference the database password and bootstrap password from Secret Manager. Grant the Cloud Run runtime identity access to those secrets. Use the assigned HTTPS service URL for the [pilot checks](#verify-each-deployment).
5. Monitor Cloud Run, registry, build, secrets, logging, and egress usage. A one-instance ceiling limits horizontal scale, while these resources still have separate billing.

```bash
IMAGE='<region>-docker.pkg.dev/<project>/<repository>/workharbor-hr:v1'
docker buildx build --platform linux/amd64 -f deployment-and-setup/Dockerfile -t "$IMAGE" --push .
```

[Deploy an image](https://cloud.google.com/run/docs/deploying) · [Service secrets](https://cloud.google.com/run/docs/configuring/services/secrets) · [Pricing and free tier](https://cloud.google.com/run/pricing) · [Budget alerts](https://cloud.google.com/billing/docs/how-to/budgets)

## Azure Container Apps + Neon

1. Create a resource group and a **Consumption** Container Apps environment near Neon. Set up a budget and review charges for separate services, including any registry and Log Analytics workspace.
2. Build the WorkHarbor image for `linux/amd64` from the repository root using `deployment-and-setup/Dockerfile` and push to an approved registry. A new Azure Container Registry can add cost. Use a private image and set registry access in Container Apps.
3. Create the Container App from the image. Enable external HTTPS ingress targeting port `8080`, set `PORT=8080`, and use zero minimum and one maximum replica. Set a startup probe to `/api/health` with enough time for Spring Boot to initialize.
4. Store sensitive values as Container Apps secrets and reference them in the environment. Deploy, open the service URL, and run the [pilot checks](#verify-each-deployment). Review compute, request, registry, and log usage independently.

[Deploy from a container image](https://learn.microsoft.com/azure/container-apps/containerapp-up) · [Container Apps billing](https://learn.microsoft.com/azure/container-apps/billing) · [Registry authentication](https://learn.microsoft.com/azure/container-apps/managed-identity-image-pull)

## Oracle Cloud Always Free VM

1. In your OCI home region, create an eligible Always Free Ubuntu instance. An Ampere A1 instance is suitable if your region has capacity. Check the shape and total allocations in the console before creating it.
2. Restrict SSH to your admin IP. For a public HTTPS pilot, allow inbound TCP 80 and 443 to the reverse proxy and point a DNS name you control at the VM. Keep the app and PostgreSQL ports private.
3. SSH into the VM and install Docker Engine and Caddy. Clone an accessible copy of the repo. On Ampere, build natively for ARM64 or supply an ARM64 image.
4. Use the [server commands below](#existing-server-or-private-lab) to build and run the container and set up TLS. Use hosted PostgreSQL or a separate database with a persistent volume and backups.
5. Run the [pilot checks](#verify-each-deployment). Monitor the Always Free resources and keep backups outside the VM because idle instances can be reclaimed.

[OCI Always Free resources](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm) · [Docker Engine on Ubuntu](https://docs.docker.com/engine/install/ubuntu/) · [Caddy HTTPS](https://caddyserver.com/docs/quick-starts/https)

## Existing server or private lab

1. On an existing Linux server, install Docker and clone the repository. Prepare a PostgreSQL database using the settings above. For a private lab that uses disposable test records, see the [H2 Docker example](README.md#build-and-run-as-one-application).
2. Create a file outside the Git checkout readable only by the deploy operator, such as `$HOME/.workharbor.env` with permissions `600`. Add the database, owner, and secure-cookie settings as plain `KEY=value` lines. Build and run from the repo root.

```bash
docker build -f deployment-and-setup/Dockerfile -t workharbor-hr:v1 .
docker run -d --name workharbor-hr --restart unless-stopped \
  --env-file "$HOME/.workharbor.env" -p 127.0.0.1:8080:8080 workharbor-hr:v1
```

3. For a public HTTPS pilot, install Caddy on the host. Point the DNS record at the server, route ports 80 and 443 to Caddy, and add a site entry like the following. Reload Caddy after verifying the configuration.

```caddyfile
hr.example.com {
    reverse_proxy 127.0.0.1:8080
}
```

4. For a private pilot, use an internal HTTPS proxy or a VPN and private DNS. Verify from a client browser. Keep PostgreSQL backups on separate storage and document service recovery.

[Docker Engine installation](https://docs.docker.com/engine/install/) · [Caddy reverse proxy](https://caddyserver.com/docs/quick-starts/reverse-proxy)

## Verify each deployment

1. Open `https://<service-host>/api/health` and check for HTTP 200. Open the app and `/swagger.html` on the same HTTPS origin.
2. Sign in as the platform owner. Register a test company separately, create a manager and employee, publish a holiday, and confirm the employee can submit leave and see the manager’s decision.
3. Restart the service and check the records persist in PostgreSQL. In the current build a restart clears in-memory browser sessions, so sign in again.
4. Remove both owner bootstrap settings after successful creation. Keep the owner account credentials in your password manager. Use the [automated smoke test](smoke-test.mjs) only on a disposable deployment because it creates test records.

Static hosts such as GitHub Pages serve the React files only. A full deployment of the current same-origin app needs a Java or Docker service. Time-limited trials such as Fly.io’s are another way to evaluate a host. [GitHub Pages overview](https://docs.github.com/pages/getting-started-with-github-pages/what-is-github-pages) · [Fly.io trial](https://fly.io/docs/about/free-trial/)
