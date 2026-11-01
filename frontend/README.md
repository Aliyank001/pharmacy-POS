# Frontend

Run npm ci once, then npm run dev. Java backend runs on 8081. Open http://127.0.0.1:5173.

The default portfolio demo has a prefilled public login (demo@mediflow.local / Demo123!), no signup, automatic sample data and a Reset demo button. Every full page reload resets the authenticated session's temporary workspace. Business logic and APIs still run in Java. See ../docs/operations/portfolio-demo.md.

Build: npm run build. No PostgreSQL is required for demo mode. No real personal or pharmacy data should be entered into this disposable sandbox.
