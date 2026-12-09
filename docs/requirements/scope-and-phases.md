> Current delivery target: disposable portfolio demo. Signup is disabled, a public demo login is provided, and PostgreSQL is disconnected in the default mode. Page refresh resets the visitor's isolated sample workspace. The database implementation below is retained as optional future client work.

# Portfolio scope

Build a single-branch Pharmacy Inventory & Billing website using Java Spring Boot, PostgreSQL and a simple React interface.

1. Backend foundation: startup, health, default-deny security and working tests.
2. Database: PostgreSQL, Spring Data JPA, validation and migrations.
3. Medicines: CRUD, DTOs, service rules, search, pagination and deactivation.
4. Inventory: batches, expiry, prices, manual stock entry and movement history.
5. Billing: server-calculated totals, transactional sales, stock deduction, receipts, insufficient-stock and expired-batch rejection.
6. Sales/dashboard: sale details, date filters, daily sales, low stock and near expiry.
7. Authentication: first-admin signup with CNIC validation, hashed password, session login/logout and CSRF protection. Keep deployment local until public demo access and provisioning are prepared.
8. Browser screens: connect medicines, inventory, checkout, sales history and dashboard to Java APIs.
9. Portfolio delivery: core business tests, sample data, README, screenshots and deployment.

## POS portfolio additions

The portfolio-demo profile now supports partial returns, refunds at original invoice prices, optional inspected-stock restocking, duplicate-request protection, mandatory reasons, stock corrections with movement history, daily gross/refund/net cash reports and CSV export. Original invoices stay immutable. Refunds are reported on processing date; net cash is not profit. Expired returns may be refunded but cannot be restocked.

The web POS retains the current draft while navigating and holds up to five bills within the browser session. Refresh resets all demo data, drafts and held bills. Held bills reserve no inventory; Java revalidates stock and prices at checkout.

These additions use a session-scoped in-memory ledger and are intentionally available in portfolio-demo only. A real client rollout still needs persisted returns/corrections, backups, access roles, accounting/tax requirements and operational testing. Cash-only sales without discounts remain the defined demo payment flow.

Out of scope: mobile/desktop apps, multi-business/branch SaaS, public signup, detailed staff permissions, Excel import/export, transfers, supplier accounting, clinic records, shifts, expenses, notifications, tax integrations and offline operation.



