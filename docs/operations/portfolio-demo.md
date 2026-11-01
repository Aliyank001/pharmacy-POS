# Portfolio demo

Default mode: portfolio-demo (medicine-demo is a compatibility alias).

Login with demo@mediflow.local / Demo123!, or use the prefilled Try demo button. Signup and CNIC collection are disabled. Every browser session receives its own Java-memory repositories. PostgreSQL auto-configuration, JPA and Flyway are excluded; there is no fallback connection or credential-file loading in this mode.

The frontend resets and seeds the authenticated visitor's workspace once on every full document load. React StrictMode shares one reset promise, so it does not cause duplicate seeding. Normal navigation and background refreshes do not reset data. Reset demo performs a full reload. Logout invalidates the session and discards its state. Tabs using the same cookie share the sandbox; distinct browser sessions do not.

POST /api/demo/reset requires login and a valid CSRF token. It clears medicines, batches, movements, sales, checkout retry records and the seed marker for the current session, then creates eight sample medicines/batches. It cannot clear another visitor's state or any PostgreSQL data.

Existing billing and validation run in Java; frontend values are estimates until checkout. No business records are persisted to disk/database in this mode. An uncertain checkout request may temporarily remain in browser sessionStorage until retry, refresh or logout; refresh clears it before rebuilding the sandbox.

The database profile preserves the old persistent implementation for future work. Do not combine database and portfolio-demo profiles. Database-specific API documentation applies to that optional mode; the portfolio mode uses the same business endpoints with temporary isolated storage instead.

Deployment still needs a Java-capable host, frontend serving/proxy setup, HTTPS secure cookies and suitable session/resource/request limits. A domain alone does not host the backend. No hosting changes are performed by this local conversion.
