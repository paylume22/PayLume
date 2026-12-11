# Local setup and free hosting

- [Free and free-allowance hosting](FREE-HOSTING.md) lists step-by-step pilot deployments and their limits.
- [Paid enterprise hosting](ENTERPRISE-HOSTING.md) compares managed production routes and lists launch criteria.

## Local development

Install JDK 25, Maven 3.6.3 or later, and Node.js 22.12+ (22 LTS is the Docker default). Confirm `java -version` and `mvn -v` both report Java 25 before building; Maven can use a different JDK than the one selected by your IDE. The commands below run from the repository root in PowerShell.

On Windows, set `JAVA_HOME` to your installed JDK 25 folder and place its `bin` directory first on `PATH` if needed.

```powershell
$env:JAVA_HOME = 'C:\Path\To\Your\JDK-25'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
mvn -v
```

Start Spring Boot in one terminal. Choose an owner login before the first start.

```powershell
$env:PAYLUME_OWNER_EMAIL = 'owner@example.test'
$ownerSecret = Read-Host 'Set the owner password (12 or more characters)' -AsSecureString
$env:PAYLUME_OWNER_PASSWORD = [System.Net.NetworkCredential]::new('', $ownerSecret).Password
mvn -f backend/pom.xml spring-boot:run
```

In a second terminal, start React.

```powershell
npm --prefix frontend ci
npm --prefix frontend run dev
```

Open [PayLume](http://localhost:5173) or [Swagger UI](http://localhost:5173/swagger.html). Vite proxies `/api` to port 8080. When launched from the backend module, local data is stored in `backend/data/`. Owner bootstrap runs only while the database has no platform owner. Use **Account → Change password** to update an existing owner’s password.

## Build and run as one application

```powershell
npm --prefix frontend ci
npm --prefix frontend run build
mvn -f backend/pom.xml clean package
java -jar backend/target/paylume-hr.jar
```

Set the owner environment variables in this terminal before running Java. Open [PayLume](http://localhost:8080) and [Swagger UI](http://localhost:8080/swagger.html). When Java is launched from the repository root, its default H2 database is created under the root `data/` folder.

With Docker installed, an equivalent local run uses a named volume. Set owner environment variables in the terminal first.

```powershell
docker build -f deployment-and-setup/Dockerfile -t paylume-hr .
docker run --rm -p 8080:8080 -e PAYLUME_OWNER_EMAIL -e PAYLUME_OWNER_PASSWORD -v paylume-data:/app/data paylume-hr
```

## Deploy a free pilot with Render and Neon

1. Create a free Neon PostgreSQL project. In **Connect**, collect the direct hostname, database name, database role, and password.
2. Publish the repository to a Git account connected to Render. In Render, create a **Blueprint** from the repository using the root `render.yaml`. The Blueprint creates one free Docker web service for React and Spring Boot.
3. Enter the values below when Render prompts for them. Use a distinct owner password and keep the database password in Render’s environment settings.
4. Deploy and open the assigned `onrender.com` address. Verify `/api/health`, sign in as the platform owner, and register a test company with a separate email. Confirm the employee-to-manager flow on the hosted deployment.
5. After the owner account exists, remove the two owner bootstrap environment variables from Render. The existing account stays in PostgreSQL.

| Environment variable | Value |
| --- | --- |
| `DATABASE_JDBC_URL` | `jdbc:postgresql://<neon-host>/<database>?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` |
| `DATABASE_USER` | Neon database role |
| `DATABASE_PASSWORD` | Neon database password |
| `PAYLUME_OWNER_EMAIL` | Your platform owner email for first startup |
| `PAYLUME_OWNER_PASSWORD` | Your first owner password |
| `SMTP_HOST` | SMTP server host for email invitations, password resets, and onboarding reminders; setup is deferred during feature development |
| `SMTP_PORT` | SMTP submission port, usually `587` |
| `SMTP_USERNAME` / `SMTP_PASSWORD` | SMTP credentials from your email provider |
| `PAYLUME_MAIL_FROM` | Verified sender address for PayLume emails |
| `PAYLUME_PUBLIC_URL` | Public app base URL used in reset links, without a trailing slash |
| `PAYLUME_MFA_ENCRYPTION_KEY` | Stable random secret (at least 32 characters) used to encrypt authenticator secrets. Configure it before Owners or Managers sign in; keep the same value across restarts and backups. |
| `SESSION_COOKIE_SECURE` | `true`, set by the Blueprint for HTTPS |
| `PORT` | Supplied by Render |

Render free web services sleep after 15 minutes of inactivity, use a monthly allowance, and have an ephemeral filesystem. Neon keeps business data outside that filesystem and has its own free-tier quotas. Confirm quotas in the provider dashboards before using the pilot. [Render free tier](https://render.com/docs/free) · [Render Blueprints](https://render.com/docs/blueprint-spec) · [Neon free plan](https://neon.com/blog/neon-free-plan-1-gb-per-project)

The Terms of Service and Privacy Policy shown during registration are draft pages for review. Complete and approve them, along with operator contact and privacy details, before opening registration to production users. Company registration works without email verification or SMTP. SMTP configuration for team invitations, password reset, and onboarding reminders is deferred during feature development. Generate a long random `PAYLUME_MFA_ENCRYPTION_KEY` (for example, `openssl rand -base64 48`) and configure it before Owners or Managers sign in; MFA secrets are encrypted using this key, so losing or rotating it prevents users from verifying their existing authenticator.

The JDBC URL verifies Neon’s server identity with Java’s trust store. [pgJDBC TLS settings](https://jdbc.postgresql.org/documentation/use/) · [Java SSL factory](https://jdbc.postgresql.org/documentation/publicapi/org/postgresql/ssl/DefaultJavaSSLFactory.html)

## Verify the workflow

Use a disposable instance. The smoke test registers two test companies and writes leave and holiday records.

```powershell
$env:DATABASE_JDBC_URL = 'jdbc:h2:mem:smoke;DB_CLOSE_DELAY=-1'
java -jar backend/target/paylume-hr.jar
```

In a second terminal, set the same owner email and password, then run:

```powershell
node deployment-and-setup/smoke-test.mjs
```

Set `PAYLUME_TEST_URL` to change the test base URL from `http://localhost:8080`. For production rollout criteria, see the [high-level design](../architecture/HLD.md).
