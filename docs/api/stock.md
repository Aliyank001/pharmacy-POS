> Current default: portfolio-demo uses a fixed public login and temporary session storage. These persistent-mode notes apply only when the database profile is explicitly selected. See ../operations/portfolio-demo.md for current demo behavior.

# Manual stock and batches

Medicines, batches and stock movements are stored in PostgreSQL and survive restarts. The website includes Inventory forms and checkout. Pack/strip unit conversion remains outside this version.

Run from backend/:

```powershell
mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run "-Dspring-boot.run.profiles=medicine-demo"
```

The local-only medicine-demo profile uses port 8081. All stock routes require admin session authentication; writes require a CSRF token. See authentication.md. The browser handles these requirements automatically.

## Add stock

First create a medicine through POST /api/medicines. Use its UUID below:

`POST /api/stock/entries`

```json
{
  "medicineId": "replace-with-medicine-uuid",
  "batchNumber": "B001",
  "expiryDate": "2027-12-31",
  "quantity": 200,
  "purchasePrice": 2.50,
  "salePrice": 3.00,
  "note": "Opening stock"
}
```

Returns 201 and the resulting batch balance. Prices are PKR per base unit. Quantity is an integer base-unit count, e.g. 200 individual tablets, not 20 strips. Unit conversion is not included. Each POST is a new stock addition; do not automatically retry a successful/uncertain request without checking movement history.

Rules:

- Medicine must exist and be active.
- Batch number is required, trimmed and uppercased, at most 60 characters.
- Quantity: 1-1,000,000 per entry; batch balance capped at 1,000,000,000.
- Expiry is a full ISO date. Past expiry is rejected on receipt. Stock remains unexpired through the specified date in Asia/Karachi; a month-only label must be entered as that month's final date.
- Prices are required, nonnegative, at most 99,999,999.99 with up to two meaningful decimal places. Zero prices and sale below purchase are permitted.
- Note is optional, at most 500 characters.
- Same medicine + normalized batch number adds to the existing balance only when expiry and both prices match. Different metadata returns 409 without changing stock or history.
- Every successful entry records MANUAL_STOCK_IN, added quantity, resulting balance, timestamp and note. Existing stock is never silently overwritten.

## Read stock

| GET route | Result |
|---|---|
| /api/stock/batches?medicineId=UUID | Batches, ordered by earliest expiry |
| /api/stock/movements?medicineId=UUID | Stock entry history, newest timestamp first |
| /api/stock/summary/UUID | totalQuantity, expiredQuantity, sellableQuantity |

Omit medicineId on batches/movements to list all records. These local demo lists are unpaginated. Unknown medicine UUID returns 404; malformed inputs return 400.

Expired quantities remain in totalQuantity and history, but are excluded from sellableQuantity. All stock belonging to an inactive medicine is also unsellable. No stock is deleted when medicine is deactivated.

## Java design

StockController -> StockService -> WorkUnit -> JpaStockRepository. Batch balances and movement records commit together. The WorkUnit database row lock serializes writes across application instances to prevent lost updates. Clock injection makes date rules testable. Memory repositories are test-only. See ../database/persistence.md.

