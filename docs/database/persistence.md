# PostgreSQL persistence

The normal application uses PostgreSQL and JPA. Memory repositories exist only for the explicit test profile. There is no silent fallback to memory when the database is unavailable.

## Local connection

Default URL: jdbc:postgresql://localhost:5432/pharmacy_db; username: postgres.

Launch from backend/. The ignored backend/local-db.properties contains spring.datasource.password. Use local-db.properties.example as a template on another machine. Never commit the real file. Environment variables DB_URL, DB_USERNAME and DB_PASSWORD can configure a deployment without a local override file.

The web workspace still uses port 8081 with medicine-demo. That profile enables sample-data loading and local binding; authentication and PostgreSQL are required.

## Schema

Flyway applies versioned migrations from src/main/resources/db/migration before Hibernate validates the entity mappings. Hibernate does not create or update tables automatically. Flyway clean is disabled. Do not edit an applied migration; add a new version for changes.

| Table | Records |
|---|---|
| admin_accounts | One admin, password hash, CNIC fingerprint and masked CNIC |
| medicines | Catalog details and active state |
| stock_batches | Medicine, normalized batch, expiry, quantity and prices |
| stock_movements | Stock additions/deductions, balance and optional sale reference |
| sales | Receipt header, totals and cash |
| sale_lines | Historical medicine/batch/price snapshots |
| sale_cart_items | Original cart order for durable checkout retry protection |
| application_state | Transaction lock row and persistent sample-data flag |
| flyway_schema_history | Applied migration versions |

In pgAdmin: pharmacy_db -> Schemas -> public -> Tables. Refresh after the first application start. Other project databases are not used.

## Transactions and concurrency

Controller -> Service -> WorkUnit -> JPA repository -> PostgreSQL.

JpaWorkUnit opens or joins a Spring transaction and locks application_state row 1 with PESSIMISTIC_WRITE before a mutation. The coarse lock intentionally serializes this single pharmacy's writes across application instances, including stock receiving, medicine changes and checkout. It favors correctness and simplicity over high throughput.

Checkout validation, FEFO allocation, deductions, movement records, original cart and receipt commit together. Any failure rolls back the complete transaction. A deferred sale foreign key permits movement inserts and receipt inserts in the same transaction, while still enforcing integrity at commit. Database constraints reject negative quantities, invalid totals and duplicate medicine/batch combinations. First-admin uniqueness is enforced in the database.

Medicine and stock responses are mapped to immutable DTO records. Sale lines and original cart items are ordered JPA element collections; receipt names, strengths and prices remain historical snapshots. CNIC/password hashes never enter response DTOs.

Sample data is inserted once per database, not once per process. The seed operation and marker commit together. Clicking the seed button after restarting does not add stock again.

## Restart behavior

Accounts, stock, sales and checkout idempotency survive restarting Java or Windows. In-memory browser sessions do not survive a Java restart, so log in again with the same account. Initial signup stays closed once the first admin exists. Old memory-demo data is not imported automatically.

## Verification

Run the normal tests without touching PostgreSQL data:

```powershell
mvn "-Dmaven.repo.local=.m2-cache" test
```

Explicit real PostgreSQL verification (requires the configured local connection):

```powershell
mvn "-Dmaven.repo.local=.m2-cache" test "-Dpharmacy.db.integration=true"
```

PostgresPersistenceTest creates a randomly named pharmacy_it_ schema inside the configured database, applies the real migration, tests a fresh application context, duplicate checkout recovery, rollback and concurrent checkouts across two application instances, then drops only that generated schema. It never resets the public schema. Without the explicit property, this test is skipped. Unit/API tests select test and use isolated memory repositories with an H2 bootstrap datasource, not the real database.

Database backup/restore and production hosting are separate upcoming operations work.

## Current portfolio default

Persistence is now optional. Select the database profile explicitly to use this implementation. portfolio-demo is the default, disables database auto-configuration and never loads local-db.properties. medicine-demo now aliases portfolio-demo. See ../operations/portfolio-demo.md.
