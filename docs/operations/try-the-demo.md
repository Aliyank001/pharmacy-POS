# Run and try the portfolio demo

No PostgreSQL or pgAdmin is needed.

Terminal 1, from backend/: mvn "-Dmaven.repo.local=.m2-cache" spring-boot:run
Terminal 2, from frontend/: npm ci (first installation), then npm run dev.

Open http://127.0.0.1:5173. Click Open demo account. Public credentials: demo@mediflow.local / Demo123!.

Eight medicines and sample batches load automatically. Try medicine editing, manual stock entry, a cash sale, receipt printing and stock history. Refresh the page or click Reset demo to restore the starting sample workspace. No signup or CNIC is required; no data is saved in PostgreSQL.

Business APIs still run on Java at 127.0.0.1:8081. Sessions and CSRF remain enabled. Each browser session is isolated; tabs sharing cookies share that session's temporary state. Logout or session expiry also discards it.

See portfolio-demo.md for details. The optional database mode is documented separately in ../database/persistence.md and is not enabled by default.
# Additional POS checks

The overview also shows purchase-cost stock valuation, out-of-stock medicines and near-expiry batches. Search Inventory by batch, medicine or movement note. Deactivate a medicine and use Reactivate to make it available again. In POS press `/` outside form fields to focus medicine search. Reports offer Today, Last 7 days and This month filters plus a 14-day sales/refund chart. Sale receipts support a thermal-width preview; choose the matching paper size in the browser print dialog.

Reset demo asks for confirmation. Network loss shows a reconnect notice; pending transactions must be retried with the same request. Page/dialog/chart animations respect the system reduced-motion preference. Success notices dismiss after six seconds, while errors remain visible.

1. Add a medicine to the POS cart, navigate to Inventory and return to POS: the draft should remain. Hold the bill, create another, then empty the cart and resume the held bill.
2. Open Sales history, choose Return / refunds, return part of a sample bill and provide a reason. Leave restock unchecked for unsuitable goods. Print the refund receipt; original sale receipts remain unchanged.
3. Try returning more than the sold balance: Java rejects it without modifying stock. Retry the same return request: Java returns the existing refund without a second stock increase.
4. In Inventory use Correct count with a reason, then inspect Movement history for the signed correction and resulting balance.
5. Open Reports, select dates and download CSV. Net cash equals gross cash sales minus refunds processed in those dates (Pakistan time).
6. Reset demo: original medicines, batches and five sample bills return; refund history, corrections and browser drafts clear. A separate incognito session remains isolated.
