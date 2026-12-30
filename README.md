# Repair Shop Manager

A portfolio project for managing the day-to-day work of an independent vehicle repair shop. The goal is to build a useful, end-to-end product—not just a collection of CRUD endpoints.

## Planned features

- Manage customers and their vehicles
- Schedule customer drop-offs and turn check-ins into repair jobs
- Open repair jobs, record symptoms and diagnostics, and track job status
- Prepare estimates for labor and parts
- Give shop staff a dashboard to find and update work
- Notify customers about appointments, estimates, and repair progress
- Give customers a secure link to review repair status and estimates

## Technology

- **Backend:** Java 21, Spring Boot, Spring Data JPA, PostgreSQL, Flyway
- **Frontend:** React and TypeScript
- **Mobile:** Flutter (optional later phase)
- **Local development:** Docker Compose
- **CI:** GitHub Actions

The shop dashboard uses staff sign-in and role-based API protection. Phase 4 adds appointment notifications and a token-protected customer repair-status portal. See [deployment](docs/DEPLOYMENT.md), [architecture](docs/ARCHITECTURE.md), and [accessibility/security notes](docs/ACCESSIBILITY.md) before using real customer data.

## Run locally

Requirements: Java 21+, Maven 3.9+, and Docker Compose.

Start PostgreSQL:

```bash
docker compose up -d db
```

To run the full-stack seeded demo in containers instead, copy `.env.example` to `.env`, change the example passwords, then follow [the demo instructions](docs/DEPLOYMENT.md#local-full-stack-demo).

Configure the initial shop owner before starting the backend. Choose a unique password of at least 12 characters; the account is created only if that username does not already exist.

```bash
export SHOP_OWNER_USERNAME=owner
printf 'Set a unique owner password (12+ characters): '
read -r -s SHOP_OWNER_PASSWORD
printf '\n'
export SHOP_OWNER_PASSWORD
export SESSION_COOKIE_SECURE=false # local HTTP only; keep true for HTTPS deployments
mvn -f backend/pom.xml spring-boot:run
```

The API runs at <http://localhost:8080>. Check its status at <http://localhost:8080/api/health>.
Flyway creates the database tables on startup.
Customer notifications use local application logging by default. To send real mail, configure SMTP with `NOTIFICATION_DELIVERY=smtp`, `NOTIFICATION_FROM`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, and `SMTP_PASSWORD`. Set `CUSTOMER_PORTAL_BASE_URL` to the publicly reachable frontend tracking URL (ending in `/track/`). Never use log delivery for production: logged messages include bearer tracking links.

Run backend checks:

```bash
mvn -f backend/pom.xml verify
```

Start the shop dashboard in a separate terminal:

```bash
cd frontend
npm ci
npm run dev
```

Open <http://localhost:5173>. The Vite development server proxies API requests to `http://localhost:8080`.

Run frontend checks:

```bash
cd frontend
npm test
npm run lint
npm run build
```

PostgreSQL development settings can be overridden with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. Compose's default credentials are for local development only. `SHOP_OWNER_USERNAME` and `SHOP_OWNER_PASSWORD` are used only to bootstrap the first owner account; they do not reset an existing account.

## Sign-in and staff roles

The API uses server-side sessions, an `HttpOnly` `SameSite=Lax` session cookie, BCrypt password hashes, and CSRF tokens for state-changing requests. Sessions expire after 30 minutes of inactivity. Keep `SESSION_COOKIE_SECURE=true` when serving over HTTPS; set it to `false` only for local HTTP development.

| Role | Permissions |
| --- | --- |
| `OWNER` | All shop workflows and staff-account management |
| `SERVICE_ADVISOR` | Customer and vehicle management, appointments, job intake, and estimate management |
| `TECHNICIAN` | View customers, vehicles, appointments, jobs, and estimates; update repair notes and job status |

The browser dashboard handles CSRF tokens and session sign-in automatically. For API clients, request `GET /api/auth/csrf` first, send its `token` value in the `X-CSRF-TOKEN` header on login, then fetch a fresh token after login for other state-changing requests. Preserve the session cookie throughout. Login uses `POST /api/auth/login` with form fields `username` and `password`; the current session is available at `GET /api/auth/me`, and sign-out is `POST /api/auth/logout`.

Owners can list and create staff accounts using `GET /api/staff` and `POST /api/staff`. The create body contains `username`, a unique `password` of at least 12 characters, and a `role` (`OWNER`, `SERVICE_ADVISOR`, or `TECHNICIAN`). Accounts can be disabled or re-enabled with `PATCH /api/staff/{id}/enabled` and `{"enabled":false}`. Passwords are never returned; the last active owner cannot be disabled.

## Project plan

See [PLAN.md](PLAN.md) for the phases, goals, and completion criteria.

## Project status

**Phase 4 — Customer updates and scheduling (complete):** staff can schedule drop-offs, check vehicles in, and send customer updates through a retryable outbox. Customers can follow a secure repair link and approve or decline the latest estimate.

**Phase 5 — Deployment and portfolio polish (in progress):** Docker-based local demo and single-host HTTPS deployment are documented; live public hosting still requires a domain, server, SMTP account, and off-site database backups.

## Screenshots

The screenshots use synthetic data from the local demo profile.

![Pitlane workshop dashboard](docs/images/workshop-dashboard.png)

![Customer repair tracking portal](docs/images/customer-tracking.png)

## Customer and vehicle API

Customer and vehicle list endpoints return paginated results (`page`, `size`, and `sort` query parameters; maximum page size is 100).

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/customers` | Create a customer |
| `GET` | `/api/customers?search=...` | List or search by name, email, or phone |
| `GET` | `/api/customers/{id}` | Get a customer |
| `PUT` | `/api/customers/{id}` | Replace a customer's details |
| `DELETE` | `/api/customers/{id}` | Delete a customer with no registered vehicles |
| `POST` | `/api/vehicles` | Register a vehicle for a customer |
| `GET` | `/api/vehicles?search=...&customerId=...` | List or search by license plate or VIN; optionally filter by customer |
| `GET` | `/api/vehicles/{id}` | Get a vehicle |
| `PUT` | `/api/vehicles/{id}` | Replace a vehicle's details |
| `DELETE` | `/api/vehicles/{id}` | Delete a vehicle |

Vehicle registration is unique per plate region; a VIN, when supplied, must be 17 valid characters and unique. Deleting a customer who still has vehicles returns `409 Conflict`. Invalid requests return `400 Bad Request`; missing resources return `404 Not Found`.

Create a customer:

```bash
# In this shell, enter the same owner credentials used to start the backend.
export SHOP_OWNER_USERNAME=owner
printf 'Owner password: '
read -r -s SHOP_OWNER_PASSWORD
printf '\n'
COOKIE_JAR=$(mktemp)
trap 'rm -f "$COOKIE_JAR"' EXIT
CSRF_TOKEN=$(curl -fsS -c "$COOKIE_JAR" http://localhost:8080/api/auth/csrf \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
curl -fsS -b "$COOKIE_JAR" -c "$COOKIE_JAR" \
  -H "X-CSRF-TOKEN: $CSRF_TOKEN" \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode "username=$SHOP_OWNER_USERNAME" \
  --data-urlencode "password=$SHOP_OWNER_PASSWORD" \
  http://localhost:8080/api/auth/login
CSRF_TOKEN=$(curl -fsS -b "$COOKIE_JAR" -c "$COOKIE_JAR" \
  http://localhost:8080/api/auth/csrf \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
curl -i -X POST http://localhost:8080/api/customers \
  -b "$COOKIE_JAR" -c "$COOKIE_JAR" \
  -H "X-CSRF-TOKEN: $CSRF_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Jamie Lee","email":"jamie@example.com","phone":"555-0101"}'
```

Register a vehicle using the customer ID from the response:

```bash
curl -i -X POST http://localhost:8080/api/vehicles \
  -b "$COOKIE_JAR" -c "$COOKIE_JAR" \
  -H "X-CSRF-TOKEN: $CSRF_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"customerId":1,"vin":"1HGCM82633A004352","licensePlate":"ABC123","plateRegion":"California","make":"Honda","model":"Accord","modelYear":2003}'
```

## Repair jobs and estimates

Repair jobs start in `INTAKE` and move through `DIAGNOSING`, `AWAITING_APPROVAL`, `APPROVED`, `IN_PROGRESS`, `READY_FOR_PICKUP`, and `COMPLETED`. Staff can cancel a job before work starts. A customer declining an estimate returns the job to diagnosis; a ready-for-pickup job may be reopened for more work.

Estimates contain labor and parts line items with quantity and unit price. The API calculates line totals and estimate totals to two decimal places. Estimates are versioned; declined and superseded versions remain available in the job's estimate history.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/repair-jobs` | Open a job for a customer and their vehicle |
| `GET` | `/api/repair-jobs?status=...&customerId=...&vehicleId=...&search=...` | List and filter or search jobs |
| `GET` | `/api/repair-jobs/{id}` | Get job details |
| `PUT` | `/api/repair-jobs/{id}/notes` | Update symptoms and diagnostic notes during intake or diagnosis |
| `PATCH` | `/api/repair-jobs/{id}/status` | Make an allowed staff status transition |
| `POST` | `/api/repair-jobs/{jobId}/estimates` | Create the next estimate version |
| `GET` | `/api/repair-jobs/{jobId}/estimates` | List estimate history |
| `GET` | `/api/repair-jobs/{jobId}/estimates/{estimateId}` | Get an estimate version |
| `POST` | `/api/repair-jobs/{jobId}/estimates/{estimateId}/send` | Send the current draft for approval |
| `POST` | `/api/repair-jobs/{jobId}/estimates/{estimateId}/decision` | Record `APPROVE` or `DECLINE` |

## Appointments

Appointments require a future drop-off time and a vehicle belonging to the selected customer. Checking in a booked appointment opens a linked repair job using the reported concern; repeating the check-in request returns the existing job rather than creating another one. Booked appointments can also be cancelled or marked as a no-show.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/appointments` | Schedule a customer drop-off |
| `GET` | `/api/appointments?from=...&to=...&status=...` | List appointments in an ISO-8601 time range |
| `GET` | `/api/appointments/{id}` | Get appointment details |
| `PATCH` | `/api/appointments/{id}/status` | Check in, cancel, or mark a booked appointment as a no-show |

## Customer notifications and repair tracking

Appointments, repair-job opening/status changes, and sent estimates enqueue email notifications in the same database transaction as the corresponding change. A background worker retries delivery with backoff up to five times; failed events can be inspected and retried by an owner. Missing customer email addresses are marked failed immediately so staff can correct the record before retrying. The default local delivery writes the complete email—including its private tracking link—to the backend log.

Customers receive a `/track/{token}` link that expires after 30 days. The random access token is stored only as a SHA-256 hash. The portal shows the current repair status and latest estimate; customers can approve or decline a sent estimate without a staff account. The decision endpoint requires a CSRF token, which the portal obtains automatically.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/customer-portal/{token}` | Read repair status and the latest estimate using the private link |
| `POST` | `/api/customer-portal/{token}/decision` | Approve or decline the latest sent estimate |
| `GET` | `/api/notifications?status=FAILED` | (Owner) Inspect queued or failed notifications |
| `PATCH` | `/api/notifications/{id}/retry` | (Owner) Retry a failed notification |

Interactive API documentation is available at <http://localhost:8080/swagger-ui.html> and the OpenAPI JSON at <http://localhost:8080/v3/api-docs>. IntelliJ HTTP Client examples are in [backend/http/repair-jobs.http](backend/http/repair-jobs.http).
