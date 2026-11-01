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

Out of scope: mobile/desktop apps, multi-business/branch SaaS, public signup, detailed staff permissions, Excel import/export, transfers, supplier accounting, clinic records, shifts, expenses, notifications, tax integrations and offline operation.



