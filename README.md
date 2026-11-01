# MediFlow PK - Pharmacy Inventory & Billing

A single-branch pharmacy website focused on Java backend development: Java 21 + Spring Boot + JPA APIs, PostgreSQL persistence, React + TypeScript + Vite interface. No mobile or desktop app is planned.

## Implemented

- Medicine CRUD, search, validation and deactivation.
- Batches, expiry, per-unit PKR prices, manual stock entry and movement history.
- FEFO cash checkout, authoritative BigDecimal totals, stock deduction, duplicate-request protection and receipts.
- Browser screens: overview, medicines, inventory, point of sale, sales history and printing.
- Sample-data button; backend startup, API, validation, concurrency and checkout tests.
- First-admin signup with CNIC validation, BCrypt passwords, session login/logout and CSRF-protected APIs.
- Flyway migrations, database constraints, durable stock/sales and transactional checkout with database locking.

## Run the website

Create an empty pharmacy_db database in PostgreSQL. Copy backend/local-db.properties.example to backend/local-db.properties and set the local password there (the real file is Git-ignored). See [database setup](docs/database/persistence.md).

Terminal 1:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run "-Dspring-boot.run.profiles=medicine-demo"
```

Terminal 2:

```powershell
cd frontend
npm ci
npm run dev
```

Skip npm ci after dependencies are installed. Open http://127.0.0.1:5173, create the first admin account, then click Load sample data. Signup closes after the first account; log in with that account afterward. The demo backend binds to 127.0.0.1:8081 so it can coexist with another project on 8080; Vite proxies /api to 8081. Business endpoints require admin authentication in every profile. Standard Maven can be used without the project-local cache option when dependencies are available in the default user cache.

Checks: backend `mvn "-Dmaven.repo.local=.m2-cache" test`; frontend `npm run build`.

## Try and extend

See [walkthrough](docs/operations/try-the-demo.md), [Medicine API](docs/api/medicines.md), [Stock API](docs/api/stock.md) and [Sales API](docs/api/sales.md).

Accounts and business data are saved in PostgreSQL and survive restarts. After restarting Java, log in again with the existing account; signup stays closed. Use synthetic details for portfolio testing. See [authentication](docs/api/authentication.md) and [persistence](docs/database/persistence.md). Production provisioning, backup/restore and deployment remain future work. Multi-branch SaaS, open multi-user registration, Excel import, clinic records and supplier accounting are outside this portfolio scope. Cash only; no tax, discounts or returns yet.

![Dashboard](docs/screenshots/dashboard.jpg)
