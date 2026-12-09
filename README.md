# MediFlow PK - Pharmacy POS portfolio demo

Interactive Java Spring Boot + React pharmacy demo. The default portfolio-demo profile requires no database and collects no signup/CNIC information.

The portfolio POS includes FEFO checkout, cash receipts, up to five held bills, partial returns with printable refund receipts, reasoned stock-count corrections, and Java-calculated daily gross/refund/net cash reports with CSV download. Returns and corrections are session-isolated demo features; the optional PostgreSQL profile does not yet persist these new ledgers.

## Try it

Click **Open demo account** to start an isolated temporary workspace. No signup or personal details are required. Public credentials remain available under Demo login details: demo@mediflow.local / Demo123!.

Terminal 1:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run
```

Terminal 2:

```powershell
cd frontend
npm ci
npm run dev
```

Skip npm ci after installation. Open http://127.0.0.1:5173 and click Try demo. Java runs on 8081; Vite proxies API requests there. The legacy medicine-demo profile is an alias for portfolio-demo.

## Demo behavior

- Signup is disabled. No real personal details are needed.
- Each browser session has isolated, temporary medicines, stock and sales in Java memory.
- Eight sample medicines and batches load automatically after login.
- Refreshing the page or clicking Reset demo discards that session's changes and reloads sample data.
- Tabs sharing a browser session share the same temporary workspace. Other browser sessions are unaffected.
- Logout/session expiry also discards temporary data. PostgreSQL, JPA and Flyway are disabled in demo mode; local database passwords are not loaded.
- Existing PostgreSQL data has not been deleted. The optional database profile retains the previous persistent implementation for future client work.

## Features

Medicine add/edit/search/deactivate, batch stock entry, expiry checks, inventory history, cash POS, Java-calculated FEFO billing, printable receipts, sales history and overview cards. Prices and medicines are illustrative. No real sales, tax, discounts or refunds are included.

## Checks

Backend: mvn "-Dmaven.repo.local=.m2-cache" test. Frontend: npm run build.

Tests cover signup closure, public demo login, absent database beans, visitor isolation, reset, authentication, stock and billing logic. Real PostgreSQL tests remain opt-in and are skipped by normal demo tests.

## Optional persistent mode

Only when explicitly needed: configure backend/local-db.properties and start with -Dspring-boot.run.profiles=database. This connects PostgreSQL and re-enables first-admin signup. See docs/database/persistence.md; the current portfolio defaults and credentials are not a client production deployment.

Online hosting, HTTPS, resource limits and portfolio presentation can be added separately. No mobile/desktop app is planned.

## Public demo hosting

The overview includes a three-step trial guide and five sample bills; About project links to the source. See [deployment instructions](docs/operations/live-deployment.md) for the Docker/Render setup, HTTPS, request limits and session limits. No database is required for the public demo.
