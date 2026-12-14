# Local setup and free hosting

- [Free and free-allowance hosting](FREE-HOSTING.md) lists step-by-step pilot deployments and their limits.
- [Paid enterprise hosting](ENTERPRISE-HOSTING.md) compares managed production routes and lists launch criteria.

## Upgrading an existing installation

Reuse your existing database URL and storage volume. The default H2 file, deployed Render service name, and JWT identifiers retain their original values so existing data and clients carry over. The server prefers `WORKHARBOR_*` environment variables and also accepts the corresponding `PAYLUME_*` variables from existing deployments. Use `backend/target/workharbor-hr.jar` for the renamed build.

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
$env:WORKHARBOR_OWNER_EMAIL = 'owner@example.test'
$ownerSecret = Read-Host 'Set the owner password (12 or more characters)' -AsSecureString
$env:WORKHARBOR_OWNER_PASSWORD = [System.Net.NetworkCredential]::new('', $ownerSecret).Password
mvn -f backend/pom.xml spring-boot:run
```

In a second terminal, start React.

```powershell
npm --prefix frontend ci
npm --prefix frontend run dev
```

Open [WorkHarbor](http://localhost:5173) or [Swagger UI](http://localhost:5173/swagger.html). Vite proxies `/api` and the generated `/v3/api-docs` contract to port 8080. When launched from the backend module, local data is stored in `backend/data/`. Owner bootstrap runs only while the database has no platform owner. Use **Account → Change password** to update an existing owner’s password.

Spring Boot settings are grouped in [application.yaml](../backend/src/main/resources/application.yaml), with development overrides in [application-dev.yaml](../backend/src/main/resources/application-dev.yaml). Set deployment-specific values and secrets through environment variables.

## Build and run as one application

```powershell
npm --prefix frontend ci
npm --prefix frontend run build
mvn -f backend/pom.xml clean package
java -jar backend/target/workharbor-hr.jar
```

Set the owner environment variables in this terminal before running Java. Open [WorkHarbor](http://localhost:8080) and [Swagger UI](http://localhost:8080/swagger.html). When Java is launched from the repository root, its default H2 database is created under the root `data/` folder.

With Docker installed, an equivalent local run uses a named volume. Set owner environment variables in the terminal first.

```powershell
docker build -f deployment-and-setup/Dockerfile -t workharbor-hr .
docker run --rm -p 8080:8080 -e WORKHARBOR_OWNER_EMAIL -e WORKHARBOR_OWNER_PASSWORD -v workharbor-data:/app/data workharbor-hr
```

## Enable JWT for API clients

Set these environment variables before starting Spring Boot. Their defaults are centralized in `backend/src/main/resources/application.yaml`.

| Variable | Default | Purpose |
| --- | --- | --- |
| `WORKHARBOR_JWT_ENABLED` | `false` | Enables the JWT endpoints and bearer authentication |
| `WORKHARBOR_JWT_SECRET` | Empty | Base64-encoded signing key with at least 32 random bytes. Share the same key across app instances in one deployment. |
| `WORKHARBOR_JWT_ACCESS_TTL` | `15m` | Access JWT lifetime |
| `WORKHARBOR_JWT_REFRESH_TTL` | `7d` | Absolute refresh session lifetime from sign-in |

After setting `WORKHARBOR_JWT_ENABLED=true` and a signing key, send your email and password as JSON to `POST /api/auth/token`. Use the response's `accessToken` in the `Authorization: Bearer` header. Send `{"refreshToken":"…"}` to `POST /api/auth/refresh` to replace both tokens, or to `POST /api/auth/revoke` to end the token session. The browser continues to use its existing cookie sign-in. Open [Swagger UI](http://localhost:8080/swagger.html) to try the enabled API endpoints.

## Enable payroll field encryption

`WORKHARBOR_PAYROLL_ENCRYPTION_ENABLED` defaults to `false`. Switch it to `true` to migrate and protect employee bank account holder names, bank names, account numbers, IFSC codes, employee PANs, pending and historical changes to those fields, and company PANs. Store `WORKHARBOR_PAYROLL_ENCRYPTION_KEY` as a deployment secret. The key must be Base64-encoded random data containing exactly 32 bytes.

1. In a disposable environment, restore a protected copy of the target database and rehearse the migration with a test key. Verify masked views, authorized reveals, employee change requests, payroll approval, and bank CSV export.
2. For the target database, take a verified backup and stop every application instance and background writer before enabling encryption. Backups and database logs from before migration can still contain plaintext and need their existing access and retention controls.
3. Set `WORKHARBOR_PAYROLL_ENCRYPTION_ENABLED=true` and the deployment key, then start one application instance. Startup encrypts the existing values in one database transaction. Successful activation logs only the number of values migrated. An error rolls back the migration so startup can be retried.
4. After verification, start the remaining instances with the same flag and key. WorkHarbor verifies the key on every startup. After activation, a database requires encryption and the original key. To restore the previous app version, restore the pre-migration backup as part of a coordinated rollback and account for any writes made after cutover.

Keep the key in the deployment secret store and back it up separately from the database. Retain it for restores of encrypted backups.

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
| `WORKHARBOR_OWNER_EMAIL` | Your platform owner email for first startup |
| `WORKHARBOR_OWNER_PASSWORD` | Your first owner password |
| `SESSION_COOKIE_SECURE` | `true`, set by the Blueprint for HTTPS |
| `PORT` | Supplied by Render |

Render free web services sleep after 15 minutes of inactivity, use a monthly allowance, and have an ephemeral filesystem. Neon keeps business data outside that filesystem and has its own free-tier quotas. Confirm quotas in the provider dashboards before using the pilot. [Render free tier](https://render.com/docs/free) · [Render Blueprints](https://render.com/docs/blueprint-spec) · [Neon free plan](https://neon.com/blog/neon-free-plan-1-gb-per-project)

The Terms of Service and Privacy Policy shown during registration are draft pages for review. Complete and approve them, along with operator contact and privacy details, before opening registration to production users. Outbound email is not implemented during feature development: team setup links are generated in the app for the Company Owner to copy and share. Email-based password recovery and onboarding reminder delivery are deferred. No SMTP environment variables are needed. MFA enrollment and enforcement are also deferred until the hardening pass, so no MFA encryption key is needed during feature development.

The JDBC URL verifies Neon’s server identity with Java’s trust store. [pgJDBC TLS settings](https://jdbc.postgresql.org/documentation/use/) · [Java SSL factory](https://jdbc.postgresql.org/documentation/publicapi/org/postgresql/ssl/DefaultJavaSSLFactory.html)

## Verify the workflow

Use a disposable instance. The smoke test registers two test companies and writes leave and holiday records.

```powershell
$env:DATABASE_JDBC_URL = 'jdbc:h2:mem:smoke;DB_CLOSE_DELAY=-1;NON_KEYWORDS=VALUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE'
java -jar backend/target/workharbor-hr.jar
```

In a second terminal, set the same owner email and password, then run:

```powershell
node deployment-and-setup/smoke-test.mjs
```

Set `WORKHARBOR_TEST_URL` to change the test base URL from `http://localhost:8080`. For production rollout criteria, see the [high-level design](../architecture/HLD.md).
