> Current default: portfolio-demo uses a fixed public login and temporary session storage. These persistent-mode notes apply only when the database profile is explicitly selected. See ../operations/portfolio-demo.md for current demo behavior.

# Medicine API

Catalog entries are stored in PostgreSQL. Batches and quantities live in the inventory module, and billing is a separate module. All records survive application restarts.

## Run locally

From backend/:

```powershell
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run "-Dspring-boot.run.profiles=medicine-demo"
```

The medicine-demo profile binds the server to 127.0.0.1:8081. All medicine endpoints require admin login, and writes require a CSRF token. The browser handles cookies and tokens automatically. For direct API calls, follow authentication.md first.

## Endpoints

| Method | Route | Behavior |
|---|---|---|
| POST | /api/medicines | Create; returns 201 with Location |
| GET | /api/medicines | List/search with pagination |
| GET | /api/medicines/{id} | Get by UUID |
| PUT | /api/medicines/{id} | Replace catalog details; preserves active state |
| PATCH | /api/medicines/{id}/deactivate | Mark inactive; no deletion |

POST and PUT JSON:

```json
{
  "name": "Panadol",
  "genericName": "Paracetamol",
  "strength": "500mg",
  "dosageForm": "Tablet",
  "manufacturer": "Demo Manufacturer"
}
```

Required: name (150 characters maximum), strength and dosageForm (60 each). Optional: genericName and manufacturer (150 each). Values are trimmed. Invalid fields return 400; unknown IDs return 404. Duplicate names are allowed, as different manufacturers and formulations may share a brand name.

List example: `/api/medicines?search=para&active=true&page=0&size=20`. Search checks brand and generic name without case sensitivity. Omit active to include both active and inactive medicines. Page starts at 0; size is 1-100. Results sort by name then ID and return content, page, size, totalElements and totalPages. A page beyond the results is empty.

PowerShell example (use an authenticated WebRequestSession in $session and a fresh CSRF token in $headers as described in authentication.md):

```powershell
$medicine = Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8081/api/medicines -WebSession $session -Headers $headers -ContentType 'application/json' -Body '{"name":"Panadol","genericName":"Paracetamol","strength":"500mg","dosageForm":"Tablet"}'
Invoke-RestMethod 'http://127.0.0.1:8081/api/medicines?search=para' -WebSession $session
Invoke-RestMethod -Method Patch -Uri "http://127.0.0.1:8081/api/medicines/$($medicine.id)/deactivate" -WebSession $session -Headers $headers
```

## Java structure

MedicineController handles HTTP; MedicineService applies rules inside WorkUnit transactions; MedicineRepository defines storage operations; JpaMedicineRepository maps MedicineEntity records to immutable Medicine DTOs. InMemoryMedicineRepository is only active in tests. See ../database/persistence.md for database integration checks.


