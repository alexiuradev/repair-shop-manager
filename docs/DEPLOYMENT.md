# Deployment

## Local full-stack demo

The demo profile inserts synthetic customers, vehicles, repair jobs in different workflow states, one sent estimate, and a future appointment. It skips seeding once the first demo customer exists. All email addresses use the reserved `example.com` domain and delivery is forced to application logs.

```bash
cp .env.example .env
# Edit .env; replace the owner username/password and local database password.
docker compose -f compose.yaml -f compose.demo.yaml up --build -d
```

Open <http://localhost:8081>, sign in with the owner credentials from `.env`, and use the estimate tracking link printed in the backend logs to see the customer portal.

```bash
docker compose -f compose.yaml -f compose.demo.yaml logs -f backend
docker compose -f compose.yaml -f compose.demo.yaml down
```

`down` stops containers but preserves the named database volume. Remove that volume only when intentionally resetting the local demo database. To run only PostgreSQL for IDE-based development, use `docker compose up -d db`.

## Single-host HTTPS deployment

The production Compose file runs PostgreSQL on an internal Docker network, the API and unprivileged Nginx containers, and Caddy as the only public entry point. Caddy provisions HTTPS automatically when the hostname resolves to this server and inbound ports 80 and 443 are reachable.

1. Point a DNS `A`/`AAAA` record at the server and allow inbound TCP 80/443 (plus restricted SSH).
2. Create a private `.env` file in the repository root. Use unique secrets from a secret manager or password generator; do not commit this file.

   ```dotenv
   SITE_DOMAIN=shop.example.org
   DB_NAME=repair_shop
   DB_USERNAME=repair_shop
   DB_PASSWORD=<unique-database-password>
   SHOP_OWNER_USERNAME=<unique-owner-name>
   SHOP_OWNER_PASSWORD=<unique-password-at-least-12-characters>
   SMTP_HOST=<smtp-host>
   SMTP_PORT=587
   SMTP_USERNAME=<smtp-username>
   SMTP_PASSWORD=<smtp-password>
   NOTIFICATION_FROM=repairs@example.org
   ```

3. Restrict `.env` permissions and start the services:

   ```bash
   chmod 600 .env
   docker compose -f compose.production.yaml up --build -d
   docker compose -f compose.production.yaml ps
   ```

4. Verify `https://shop.example.org/api/health`, sign in, and check the notification queue. The portal URL is derived from the HTTPS domain. The production Spring profile requires the database, owner, SMTP, and portal settings; it enables secure session cookies, forwarded-header handling, and schema validation.

Flyway applies pending migrations on startup. Back up PostgreSQL before upgrades; this project does not automatically roll migrations back. A basic on-host backup can be created with:

```bash
docker compose -f compose.production.yaml exec -T db \
  sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' > "repair-shop-$(date +%F).sql"
```

Copy backups off the server, encrypt them, and periodically test restoring to a separate database. Do not publish database port 5432 or the backend port. Use `docker compose -f compose.production.yaml logs backend` to troubleshoot failed mail; the owner notification endpoint exposes sanitized error details for manual retry.

### Hosting and restore caveats

This repository supplies a reproducible single-server deployment, but does not provision a domain, cloud account, server, email provider, or off-site backups. The included PostgreSQL volume is persistent but is not itself a backup or a managed high-availability database. Configure those external services before using real customer data.
