# Local setup

Requirements: Java 21 or compatible newer JDK, Maven 3.9+, Node 22.12+. Database installation is not required for the default portfolio demo.

From backend/: mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run
From frontend/: npm ci (first time), then npm run dev.
Open http://127.0.0.1:5173 and use demo@mediflow.local / Demo123! or the prefilled Try demo button.

Backend uses 8081; frontend uses 5173. Keep both running. Ctrl+C stops a development process. Omit maven.repo.local if using the default Maven cache; -o is optional only when dependencies are already cached.

Default profile: portfolio-demo. Legacy medicine-demo selects it too. No local-db.properties file is imported in demo mode and no database connection is made. Every full page refresh rebuilds the authenticated browser session's temporary sample workspace. See portfolio-demo.md.

Checks: mvn "-Dmaven.repo.local=.m2-cache" test (backend); npm run build (frontend).

The old PostgreSQL implementation remains optional behind the explicit database profile. See ../database/persistence.md; those persistence instructions do not apply to the default demo. Existing database records are not deleted by this conversion.
