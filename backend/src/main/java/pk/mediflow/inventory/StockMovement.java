package pk.mediflow.inventory;

import java.time.Instant;
import java.util.UUID;

public record StockMovement(UUID id, UUID batchId, UUID medicineId, String type,
        long quantity, long balanceAfter, Instant recordedAt, String note, UUID saleId) {
    public StockMovement(UUID id, UUID batchId, UUID medicineId, String type, long quantity,
            long balanceAfter, Instant recordedAt, String note) {
        this(id, batchId, medicineId, type, quantity, balanceAfter, recordedAt, note, null);
    }
}
