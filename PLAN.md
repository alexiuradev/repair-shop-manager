# Project Plan

## Product goal

Build a focused management system for a small independent vehicle repair shop. Shop staff should be able to follow a vehicle from customer check-in through diagnosis, estimate approval, repair, and pickup.

## Phases

### Phase 0 — Foundation (complete)

- [x] Create the repository structure and project documentation
- [x] Add a runnable Spring Boot backend and health endpoint
- [x] Add PostgreSQL development setup with Docker Compose
- [x] Add a backend CI workflow

**Done when:** the backend starts locally, the health endpoint responds, and CI runs the backend checks.

### Phase 1 — Customers and vehicles (complete)

- [x] Define customer and vehicle models and database migrations
- [x] Add validated create, read, update, and delete APIs
- [x] Search customers and find vehicles by license plate or VIN
- [x] Add focused service and API tests

**Done when:** a shop can reliably find a customer and their vehicle using the API.

### Phase 2 — Repair jobs and estimates (complete)

- [x] Create repair jobs linked to a customer and vehicle
- [x] Record reported symptoms, diagnostics, labor, and parts
- [x] Add estimate totals and customer approval tracking
- [x] Enforce allowed job-status transitions
- [x] Document the API with OpenAPI and example requests

**Done when:** a job can move from intake through approval and repair to completion, with its estimate history intact.

### Phase 3 — Shop dashboard (complete)

- [x] Build a React and TypeScript application
- [x] Show active jobs, status, vehicle, and next action
- [x] Add customer, vehicle, and job search/detail screens
- [x] Add authentication and shop-staff roles
- [x] Add frontend tests and a responsive layout

**Done when:** shop staff can complete the core workflow from the browser.

### Phase 4 — Customer updates and scheduling (complete)

- [x] Schedule appointments and record vehicle check-in
- [x] Notify customers about appointments, estimates, and repair-status changes
- [x] Provide a secure customer view with estimate approval or decline
- [x] Queue notifications transactionally, retry failures, and avoid duplicate events

**Done when:** customers can receive timely updates without staff manually composing each message.

### Phase 5 — Deployment and portfolio polish (in progress)

- [x] Add production configuration, container builds, and deployment instructions
- [x] Add realistic seeded demo data and portfolio screenshots
- [ ] Publish a live demo where practical
- [x] Document architecture, trade-offs, and API examples
- [x] Review accessibility, security, and operational behavior

**Done when:** a prospective client can understand the project, try the demo, and see how to run it. Public hosting remains dependent on a domain, server, and external service credentials.

### Optional Phase 6 — Flutter companion app

- [ ] Decide whether a mobile app solves a real shop or customer need
- [ ] Reuse the existing API for the selected mobile workflows
- [ ] Add mobile-specific tests and release instructions

This phase is optional; it should only be started after the web workflow is useful and complete.

## Scope principles

- Build and test one useful workflow at a time.
- Keep the first version a modular Spring Boot application; add distributed services only for a demonstrated need.
- Do not collect payments or store sensitive payment details in the initial release.
- Keep credentials out of source control and use environment-based configuration.
