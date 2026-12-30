# Accessibility and release checklist

## Implemented checks

- Use semantic page landmarks and headings, labelled controls, and descriptive names for icon-only buttons.
- Loading and portal updates expose polite live regions; errors are associated with alert semantics.
- Keyboard focus indicators are visible for buttons, links, and form controls.
- Dashboard tables and forms reflow on narrow viewports; the customer portal has a single-column mobile layout.
- The customer tracking page does not require a staff account or pointer-only interaction.

Before a public release, manually test every workflow using keyboard-only navigation and a screen reader, check text and status colors for contrast, verify dialog focus entry/escape/return behavior, and test at 200% zoom. Automated component tests do not replace assistive-technology testing.

## Security and operations

- Keep production secrets outside source control and use HTTPS; production Compose keeps the database private and sets secure session cookies.
- Do not enable local log delivery in production: log messages contain customer details and tracking links. Configure a private SMTP account and protect application logs.
- Keep tracking URLs private; anyone with a valid link can view that repair until its 30-day expiration.
- The reverse proxy rate-limits staff login attempts; continue monitoring authentication logs and review limits if access patterns change.
- Review staff roles and disable unused accounts. Use unique owner credentials and rotate compromised secrets.
- Check `/api/health`, container health, disk capacity, notification failures, and database backup age.
- Back up before migration releases and test restores. Configure provider-side firewall, patching, and encrypted off-site backup retention.
- The sample Compose deployment is single-host and not highly available. Complete a deployment-specific security and privacy review before storing real customer information.
