# Try the pharmacy website

## Start

First create pharmacy_db and configure backend/local-db.properties as described in ../database/persistence.md. Flyway creates all tables on application startup.

Terminal 1 (Java backend):

```powershell
cd "E:\ALIYAN PROJECT\pharmacy POS\backend"
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run "-Dspring-boot.run.profiles=medicine-demo"
```

Terminal 2 (React frontend):

```powershell
cd "E:\ALIYAN PROJECT\pharmacy POS\frontend"
npm ci
npm run dev
```

After the first installation, skip npm ci unless dependencies change. Open http://127.0.0.1:5173. Both processes must stay running. Stop each with Ctrl+C.

## Walkthrough

1. Click Create admin account on the login screen. Enter synthetic name, email, CNIC, strong password and matching confirmation. The first signup signs you in and closes registration. Later, use the same email/password to log in. Click Load sample data to create eight sample medicines and batches once per database.
2. Overview shows today's sales, active medicine count, low stock and near-expiry counts.
3. Medicines: search, add/edit catalog details or deactivate a medicine.
4. Inventory: add stock with medicine, batch, full expiry date, base-unit quantity and per-unit PKR prices. Matching batches accumulate; conflicting expiry/prices are rejected.
5. Point of sale: select a medicine tile, change quantity, enter cash or click Exact, then Complete sale.
6. Read/print the receipt. Java chooses batches and calculates the final total.
7. Inventory shows reduced balances and SALE movements. Sales history shows the bill and lets you reprint it. Overview sales totals refresh.
8. Try cash below the total, an oversized cart or invalid stock details to inspect validation.

This is a local, session-authenticated demo bound to 127.0.0.1. Accounts and pharmacy data are saved in PostgreSQL and survive Java restarts. Initial signup remains closed once an admin exists. Log out with the top-bar button; browser refresh preserves a valid session until logout or expiry. CNIC validation checks format, not NADRA identity. Public deployment, backup/restore, returns, discounts and tax are future work. Quantities use individual units, not packs/strips. Prices and sample data are illustrative.


The pharmacy demo API runs on port 8081 so it can coexist with another application on 8080. The website refreshes workspace data every 15 seconds and after successful actions.

