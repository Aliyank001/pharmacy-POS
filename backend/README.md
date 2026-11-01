# Java backend

Java 21 target, Spring Boot 4.1.1, JPA, Flyway and PostgreSQL. The normal application requires the database; memory stores are test-only.

From backend/, configure local-db.properties (Git-ignored) using local-db.properties.example. The database is pharmacy_db on localhost:5432 with user postgres. Never put the password in a tracked file.

```powershell
mvn "-Dmaven.repo.local=.m2-cache" test
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run "-Dspring-boot.run.profiles=medicine-demo"
```

The local profile runs on 127.0.0.1:8081 and enables sample-data loading; it still requires admin login. Health: GET /api/health. Business writes require CSRF tokens. Stop with Ctrl+C.

Controller -> Service -> WorkUnit -> JPA repository -> PostgreSQL. Flyway creates the schema and Hibernate validates mappings. Medicines, batches, stock movements, receipts, original checkout carts, the first admin and the sample-data marker survive restarts. Sessions are in memory, so log in again after restarting Java.

See ../docs/database/persistence.md, ../docs/api/authentication.md and ../docs/operations/try-the-demo.md.

Normal tests use memory repositories with an H2 bootstrap datasource. Real PostgreSQL persistence verification is opt-in:

```powershell
mvn "-Dmaven.repo.local=.m2-cache" test "-Dpharmacy.db.integration=true"
```

That test uses and removes only a generated pharmacy_it_ schema, not application data in public. Mockito is excluded because real application contexts and HTTP are used instead of mocks.
