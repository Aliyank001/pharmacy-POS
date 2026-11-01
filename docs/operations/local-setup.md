# Local setup

Requirements: Java 21 or compatible newer JDK, Maven 3.9+, Node 22.12+, and a running PostgreSQL server. This workspace uses Java 23, Node 24 and PostgreSQL 18.

## Database

Create pharmacy_db in pgAdmin. Tables are created by Flyway; do not create them manually.

Default connection: localhost:5432, database pharmacy_db, username postgres. Copy backend/local-db.properties.example to backend/local-db.properties and set spring.datasource.password there. The real local file is ignored by Git. Spring imports this properties file when launched from backend/; it does not automatically read .env files. DB_URL, DB_USERNAME and DB_PASSWORD can configure a deployment without a local override file. See ../database/persistence.md.

PostgreSQL must be running, but pgAdmin does not need to remain open. No Docker installation is needed for this existing local PostgreSQL setup.

## Start Java

From backend/:

```powershell
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run "-Dspring-boot.run.profiles=medicine-demo"
```

The local profile uses 127.0.0.1:8081 to avoid the other application on 8080. Health: http://127.0.0.1:8081/api/health. Stop with Ctrl+C.

Maven's standard default cache can also be used by omitting the maven.repo.local option. Add -o only when required dependencies are already cached.

## Start the website

From frontend/: npm ci, then npm run dev. Skip npm ci when dependencies are already installed. Open http://127.0.0.1:5173. Vite proxies /api to port 8081.

Create the first admin account, then load sample data or add medicines and stock manually. Signup remains closed after the first admin exists. Accounts and business data survive restart; sessions do not, so sign in again. Health/setup/auth bootstrap endpoints are public, business APIs require admin authentication, and writes require CSRF tokens.

## Checks

Backend: mvn "-Dmaven.repo.local=.m2-cache" test. Frontend: npm run build. Real database tests: add -Dpharmacy.db.integration=true to the Maven test command; these use a temporary isolated schema. See persistence.md for details and the full web walkthrough in try-the-demo.md.
