# Shop dashboard

React and TypeScript dashboard for the Repair Shop Manager API.

Run `npm ci` and `npm run dev` from this directory. The Vite server proxies `/api` requests to the backend at `http://localhost:8080`; see the repository README for database setup and owner-account configuration.

The dashboard uses the backend's session cookie and CSRF token endpoints. Keep it on the same origin as the API (or behind a same-origin reverse proxy) so browser sessions and CSRF protection work correctly.

Run `npm test`, `npm run lint`, and `npm run build` before submitting changes.
