# Frontend

React + TypeScript browser interface for a single-branch pharmacy website. Run `npm ci`, then `npm run dev`; check with `npm run build`. The Java backend must run with the medicine-demo profile on port 8081. Vite proxies API requests there.

Screens: overview, medicine add/edit/deactivate, batch inventory and movements, manual stock entry, cash POS, printable receipts, and sales history with date/invoice filters. Load sample data to try a sale immediately. See ../docs/operations/try-the-demo.md.

The website uses real Java APIs and cookie-based session authentication. Login/signup screens validate CNIC, password confirmation and account details; the top bar shows the admin name and logout. Signup is available only for the first admin. Accounts and business records are saved in PostgreSQL and survive backend restart; only the login session ends. Only an uncertain checkout request is retained in browser sessionStorage for retry; logout clears it. Passwords/CNIC are not saved in browser storage.


