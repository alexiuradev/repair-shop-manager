# Architecture and API guide

## System shape

Pitlane is a modular monolith: a React/TypeScript single-page app uses a Spring Boot JSON API, which persists to PostgreSQL. Flyway owns schema changes. A small outbox worker sends customer email; it is deliberately not a separate service.

```mermaid
flowchart LR
    Staff[Shop staff browser] -->|HTTPS, session cookie, CSRF| Web[Nginx / React]
    Customer[Customer tracking link] -->|HTTPS, expiring bearer token| Web
    Web -->|same-origin /api proxy| API[Spring Boot API]
    API -->|JPA and Flyway| DB[(PostgreSQL)]
    API -->|business transaction| Outbox[(Notification outbox)]
    Outbox --> Worker[Scheduled delivery worker]
    Worker -->|local logs or SMTP| Email[Customer email]
    Worker -->|hash token, not raw token| Tokens[(Portal token hashes)]
    Customer -->|status and estimate decision| API
```

## Main workflows

### Shop staff

1. `GET /api/auth/csrf` establishes the CSRF token; `POST /api/auth/login` creates a server-side session.
2. Staff search `GET /api/customers`, `/api/vehicles`, `/api/repair-jobs`, and `/api/appointments`.
3. Advisors create an appointment or repair job. Checking in an appointment creates one linked repair job.
4. Staff record diagnostics, create and send a versioned estimate, then update repair status.
5. Each customer-facing change inserts a uniquely keyed outbox event in the same database transaction. Delivery retries independently of the shop request.

### Customer

1. An email contains a random 256-bit tracking token. Only its SHA-256 hash is persisted, and the link expires after 30 days.
2. `GET /api/customer-portal/{token}` returns the job status and latest estimate without returning the customer's contact details.
3. `POST /api/customer-portal/{token}/decision` accepts `APPROVE` or `DECLINE`, with CSRF protection. Only the latest sent estimate can be decided.

## Design decisions and trade-offs

- **One deployable backend:** customer, vehicle, job, estimate, appointment, notification, and portal modules share one Spring application and database. This keeps a small shop deployment understandable while preserving module boundaries.
- **PostgreSQL plus Flyway:** durable relational constraints protect ownership links, estimate versions, and notification dedupe keys. Production starts with `ddl-auto=validate`; migrations make schema changes explicit.
- **Session authentication for staff:** HttpOnly cookies avoid exposing staff credentials to browser JavaScript. CSRF tokens protect writes. Role checks distinguish owners, service advisors, and technicians.
- **Transactional outbox:** a committed shop change cannot lose its email event. Delivery is at-least-once: SMTP may accept a message just before a process crash, so a retry can send it again. Deterministic keys deduplicate appointment, job-open, and estimate events; each valid status transition gets its own event key.
- **Hashed bearer links:** high-entropy random tokens are practical for a customer without an account. They are capabilities, not identity proof; anyone holding a link can view that repair. Expiration, limited response fields, HTTPS, and `Referrer-Policy: no-referrer` reduce exposure.
- **No payments or sensitive payment data:** out of scope for this portfolio version.

## API conventions

- Lists are paginated with `page`, `size`, and `sort`; the maximum page size is 100.
- Invalid input returns `400`, missing resources return `404`, invalid state transitions return `409`, and unauthenticated staff requests return `401`.
- Shop writes use JSON and require `X-CSRF-TOKEN`. The browser client handles session cookies and CSRF refresh.
- The full interactive contract is generated at `/swagger-ui.html`; `/v3/api-docs` is the OpenAPI document.
- Owners can inspect notification delivery with `GET /api/notifications?status=FAILED` and retry one with `PATCH /api/notifications/{id}/retry`.

## Operational boundaries

The single-host Compose deployment is a small-shop starting point, not a high-availability architecture. Use managed PostgreSQL or add tested database backups, monitor disk and notification failures, restrict server ingress to SSH/HTTP/HTTPS, and test restore procedures before relying on production data.
