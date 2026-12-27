# Current

Smart EV Charging Network for COMP 301, Fall 2026. This classroom simulator lets a driver select a point in Istanbul, reserve or cancel it, simulate a charging session and view an itemized bill. All stations and prices are sample data. The system never charges a payment method.

![Explore page](docs/evidence/home.png)

## Start on Windows

1. Extract the complete ZIP to a short path, such as `C:\Projects\Current`. Keep all folders together. Open Docker Desktop with the WSL 2 backend and Linux containers. Wait for the engine to start.
2. Double-click **Start.cmd** in the directory containing `compose.yaml`. The launcher creates a private local `.env`, builds the applications, starts the seven containers, checks each Spring Boot health endpoint and opens [Current](http://localhost:8080). The first build needs internet for base images, Maven dependencies and npm packages. Leave the window open while the build runs.
3. Click **Reserve** on an available point, then **Create account**. Supply a test email, for example `driver@example.test`, and a unique test password of at least eight characters. There are no preconfigured credentials. Confirm the reservation, start charging, wait several seconds, then stop. Check **My activity** for the bill. Each real second simulates one charging minute.
4. Double-click **Stop.cmd** when finished. This removes the containers but preserves the databases and broker volumes. Run **Start.cmd** again to resume with the same accounts.

Only Docker Desktop with Compose v2 and a browser are needed for this route. Windows PowerShell runs the launcher. You do not need to install Java, PostgreSQL, Node, RabbitMQ or a separate IDE to run the containerized application. Development options appear below.

## Local setup in a terminal

Run in the project root. On Windows use `.\Start.cmd` in PowerShell. With Bash on Linux or macOS and OpenSSL installed, run

```sh
sh scripts/init-env.sh
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

Allow time for the JVMs to start. The public UI is [http://localhost:8080](http://localhost:8080). Use `docker compose down` to stop it. To follow a problem, use `docker compose logs --tail 80` or `docker compose logs -f billing charging`. Run `docker compose restart web` if you independently recreate a backend container and the proxy still uses its old address.

### Configuration

The generator assigns independent random values to the eight variables listed in `.env.example`. The two application keys are JWT_SECRET for two-hour HS256 tokens and INTERNAL_SECRET for internal calls. ADMIN_PASS initializes PostgreSQL. Each database owner has a separate password. MQ_PASS authenticates the RabbitMQ client. Never commit, upload, print or share the generated `.env`. Keep it with the local volumes. Replacing it without updating the database and broker credentials will break sign-in to those resources. The Docker and Git ignore files exclude it.

On initial startup, PostgreSQL runs `infra/init.sh` and creates four databases with private roles. Hibernate creates tables. Station seeds eight points when the outlet table is empty. RabbitMQ declares durable queues through the Spring applications. PostgreSQL and RabbitMQ run on the private Compose network. The web and API ports bind to the local computer only.

For an intentional **permanent deletion of all demo records and queues**, `docker compose down -v` discards both named volumes. Ordinary shutdown does not require this option. If a previous installation remains, keep its original .env or back up its data before any reset.

### Common startup problems

- **Docker engine unavailable.** Open Docker Desktop, wait until it is running and check `docker info`. If Docker requests a WSL update, finish it and restart Docker Desktop.
- **Port already in use.** Stop other applications using ports 8080 through 8084. Earlier Spring Boot lab applications may still be running.
- **Cannot reach Maven Central, Docker Hub or npm.** Check connectivity and Docker Desktop's network settings, then rerun Start.cmd. Once built, `docker compose up -d` can reuse local images.
- **HTTP 502 or an empty list.** Run `docker compose ps` and inspect logs. Wait for the services to start. If containers exit with memory errors, close other VMs or increase resources available to Docker.
- **Authentication fails.** Use Create account on a fresh installation. After two hours sign in again. Do not use a personal password.
- **Billing is delayed.** Confirm that broker, charging and billing are running. The browser polls for results. Failed messages move to `current.failed.v1` after three processing attempts.

## Architecture and API

![Service connections](docs/architecture.png)

| Component | Local access | Responsibility |
| --- | --- | --- |
| React and NGINX | [8080](http://localhost:8080) | Browser workflow and API routing |
| Station | [Swagger 8081](http://localhost:8081/swagger-ui/index.html) | Points, search and driver accounts |
| Reservation | [Swagger 8082](http://localhost:8082/swagger-ui/index.html) | Occupancy, ownership and booking transitions |
| Charging | [Swagger 8083](http://localhost:8083/swagger-ui/index.html) | Simulation, timing and event delivery |
| Billing | [Swagger 8084](http://localhost:8084/swagger-ui/index.html) | RabbitMQ consumer, calculation and history |

The JSON API descriptions are in [docs/openapi](docs/openapi). Each service also exposes `/v3/api-docs` and `/actuator/health`. Swagger defines a bearer scheme globally. Public sign-up, login, station reads and occupied ID reads work without a token. Register or log in at Station and paste only the token value into **Authorize** for private calls. Internal claim and finish routes require a separate service credential and are blocked by the web gateway.

The [system design](docs/System-Design.pdf) covers entity fields, event contracts, API status codes, timeouts and recovery. The [editable diagram](docs/architecture.dot) uses Graphviz. To edit Java code, open the root `pom.xml` with JDK 21 in IntelliJ. Each service has its own main class, Maven module and application properties. Common contains wire contracts and shared infrastructure only.

## Tests and development

- **Windows with Docker only.** Start the system, then run **Test.cmd** from the same folder. It uses the Dockerfile verify target to run Maven and a disposable Python container on the default project network to test the running system. The workflow creates two demo accounts and sample records. Use a free CCS2 connector and avoid simultaneous manual changes during the run. A previously successful Docker build step may come from cache.
- **Java 21.** Run `.\mvnw.cmd verify` on Windows or `./mvnw verify` in Bash. The Maven Wrapper obtains Maven 3.9.11. The JUnit 5, Mockito and H2 tests need no live containers.
- **React.** For local development with Node.js 24, start the Compose stack, open `frontend`, run `npm ci` and then `npm run dev`. Vite forwards /api to port 8080. Use `npm run build` for the production build.
- **HTTP and messaging.** With Python 3.10+ run `python scripts/workflow.py` against the running stack. The script checks conflicts, user isolation, billing and the end-to-end workflow. To exercise recovery on an isolated local demo, run `python scripts/outage.py`. It stops and restarts Billing.
- **Browser.** With point 101 free, install Playwright in a Python virtual environment with `python -m pip install playwright` and `python -m playwright install chromium`. Run `python scripts/browser.py`. Browser screenshots are saved in the working directory. These commands are optional.
- **CI.** [.github/workflows/ci.yml](.github/workflows/ci.yml) runs the Maven suite, builds and starts the Compose stack, tests public APIs through NGINX and removes its temporary runner volumes. It runs on push and pull request. No image registry or automatic cloud deployment is configured.

The [test report](docs/Testing-Report.pdf) and [evidence](docs/evidence) distinguish local results from remaining deployment checks. The [presentation](docs/Current.pptx) includes speaker notes. Follow [the demo script](docs/Demo.md) to show a normal session and a Billing outage.

## Deployment and cost

The project uses the local fallback in section 7.3 of the brief. The only demo URL is [http://localhost:8080](http://localhost:8080) on the host PC. No cloud account, third-party database or remote registry is needed. Container images build locally. The Docker host supplies all compute and storage. The demo becomes unavailable when that host sleeps or Docker stops. Local named volumes persist until explicitly deleted.

| Provider or resource | Decision and limitations |
| --- | --- |
| Docker Desktop and local Compose | Local classroom deployment with four JVMs, NGINX, PostgreSQL and RabbitMQ. Use eligible educational access. Initial downloads require internet. |
| GitHub and GitHub Actions | Workflow supplied for a repository. Standard hosted runners in public repositories are free. Private repositories have account-specific compute and storage allowances. Verify remaining quota and payment settings before enabling Actions. Avoid paid runners. |
| Azure Container Apps Consumption | Evaluated but unused. The free monthly allowance is shared per subscription at 180,000 vCPU-seconds, 360,000 GiB-seconds and two million HTTP requests. Usage beyond it and supporting resources can incur charges. No verified cost-free combination for continuous database and broker hosting was established. |

Pricing references checked on 27 December 2026 include [Microsoft Learn](https://learn.microsoft.com/en-us/azure/container-apps/billing) and [GitHub Docs](https://docs.github.com/en/billing/concepts/product-billing/github-actions). Recheck the account terms before any hosted run. This project does not require paid credits.

## Known limitations

The local app uses HTTP, a shared signing secret, short-lived browser session storage, static station data and a single database server. Reservations hold a point immediately until cancellation or completion and have no automatic expiry. Use View session to retry an interrupted claim. The delivery worker assumes one Charging instance. The dead-letter queue requires manual review. Production use would require stronger network and key isolation, operational monitoring, migrations and recovery for abandoned bookings. The simulator excludes physical hardware, GPS and payment gateways.
