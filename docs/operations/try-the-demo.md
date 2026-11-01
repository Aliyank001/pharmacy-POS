# Run and try the portfolio demo

No PostgreSQL or pgAdmin is needed.

Terminal 1, from backend/: mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run
Terminal 2, from frontend/: npm ci (first installation), then npm run dev.

Open http://127.0.0.1:5173. Click the prefilled Try demo button. Public credentials: demo@mediflow.local / Demo123!.

Eight medicines and sample batches load automatically. Try medicine editing, manual stock entry, a cash sale, receipt printing and stock history. Refresh the page or click Reset demo to restore the starting sample workspace. No signup or CNIC is required; no data is saved in PostgreSQL.

Business APIs still run on Java at 127.0.0.1:8081. Sessions and CSRF remain enabled. Each browser session is isolated; tabs sharing cookies share that session's temporary state. Logout or session expiry also discards it.

See portfolio-demo.md for details. The optional database mode is documented separately in ../database/persistence.md and is not enabled by default.
