# Java backend

Default profile portfolio-demo: fixed public demo login, session-isolated Java memory storage, no signup or PostgreSQL connection. Java 21 target, Spring Boot, session cookies and CSRF protection remain.

```powershell
mvn "-Dmaven.repo.local=.m2-cache" test
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run
```

Local API: 127.0.0.1:8081. Login: demo@mediflow.local / Demo123!. POST /api/demo/reset restores sample data for the authenticated browser session. See ../docs/operations/portfolio-demo.md.

The optional database profile retains JPA/Flyway persistence and first-admin signup. It must be selected explicitly and configured with the ignored local-db.properties file. Existing database data is not deleted by demo mode. Real PostgreSQL tests use that database profile and remain opt-in with -Dpharmacy.db.integration=true.
