# Repair Shop Manager

A portfolio project for managing the day-to-day work of an independent vehicle repair shop. The goal is to build a useful, end-to-end product—not just a collection of CRUD endpoints.

## Planned features

- Manage customers and their vehicles
- Open repair jobs, record symptoms and diagnostics, and track job status
- Prepare estimates for labor and parts
- Give shop staff a dashboard to find and update work
- Keep customers informed about approvals and repair progress

## Technology

- **Backend:** Java 21, Spring Boot, Spring Data JPA, PostgreSQL, Flyway
- **Frontend:** React and TypeScript
- **Mobile:** Flutter (optional later phase)
- **Local development:** Docker Compose
- **CI:** GitHub Actions

The shop dashboard is an internal development preview. Staff sign-in and role protection are not implemented yet, so do not expose the API or dashboard publicly. Customer-facing features and the Flutter app are planned for later phases.

## Run locally

Requirements: Java 21+, Maven 3.9+, and Docker Compose.

Start PostgreSQL:

```bash
docker compose up -d db
```

Start the backend:

```bash
mvn -f backend/pom.xml spring-boot:run
```

The API runs at <http://localhost:8080>. Check its status at <http://localhost:8080/api/health>.
Flyway creates the database tables on startup.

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

PostgreSQL development settings can be overridden with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. Compose's default credentials are for local development only.

## Project plan

See [PLAN.md](PLAN.md) for the phases, goals, and completion criteria.

## Project status

**Phase 3 — Shop dashboard (in progress):** responsive React workspace for repair jobs, customers, and vehicles. Authentication and shop-staff roles remain to be added.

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
curl -i -X POST http://localhost:8080/api/customers \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Jamie Lee","email":"jamie@example.com","phone":"555-0101"}'
```

Register a vehicle using the customer ID from the response:

```bash
curl -i -X POST http://localhost:8080/api/vehicles \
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

Interactive API documentation is available at <http://localhost:8080/swagger-ui.html> and the OpenAPI JSON at <http://localhost:8080/v3/api-docs>. IntelliJ HTTP Client examples are in [backend/http/repair-jobs.http](backend/http/repair-jobs.http).
