> Current default: portfolio-demo uses a fixed public login and temporary session storage. These persistent-mode notes apply only when the database profile is explicitly selected. See ../operations/portfolio-demo.md for current demo behavior.

# Cash checkout and sales

Use the local medicine-demo profile. All sales routes require admin login; checkout requires a CSRF token. See authentication.md. Accounts, stock, receipts and original checkout requests are stored in PostgreSQL and survive restarts. No tax, discounts, returns or non-cash payments are included.

## Checkout

POST /api/sales/checkout

```json
{
  "checkoutId": "a-new-uuid-for-this-cart",
  "items": [{"medicineId": "medicine-uuid", "quantity": 2}],
  "cashReceived": 100.00
}
```

Each cart contains 1-100 unique medicine IDs. Quantities must be integers from 1 to 1,000,000. The server selects unexpired batches in earliest-expiry order, checks active status and availability, and calculates line prices and totals from stored batch prices using BigDecimal. One medicine may produce multiple receipt lines when batches have different prices.

Cash must cover the full total and have at most 2 meaningful decimal places. All cart lines and cash are validated before deductions. A successful checkout records negative SALE stock movements, an immutable receipt and change. Unavailable/invalid carts leave stock and sales unchanged.

The checkoutId is also the sale ID and an idempotency key: retry the identical items and cash with the same UUID to receive the existing receipt without another deduction. Changing a completed request with the same UUID returns 409. The web UI retains uncertain checkouts in sessionStorage and retries the original payload. Original cart order and amounts are stored in PostgreSQL; retry protection survives a backend restart.

GET /api/sales returns receipts, newest first. Optional from/to ISO dates filter inclusively in Asia/Karachi time. GET /api/sales/{id} retrieves one receipt; missing IDs return 404. Lists are unpaginated for this portfolio demo.

WorkUnit PostgreSQL transactions and a pessimistic pharmacy lock serialize checkout against stock additions and medicine edits/deactivation across application instances. Stock, movements, receipt and original cart roll back together on failure. Real PostgreSQL tests verify rollback and competing checkouts. Cashier attribution on sale records and public deployment hardening remain future work.

