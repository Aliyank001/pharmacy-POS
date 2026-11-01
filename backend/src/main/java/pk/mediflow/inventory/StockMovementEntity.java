package pk.mediflow.inventory;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "stock_movements")
public class StockMovementEntity {
    @Id private UUID id;
    @Column(nullable = false) private UUID batchId;
    @Column(nullable = false) private UUID medicineId;
    @Column(nullable = false, length = 30) private String type;
    @Column(nullable = false) private long quantity;
    @Column(nullable = false) private long balanceAfter;
    @Column(nullable = false) private Instant recordedAt;
    @Column(nullable = false, length = 500) private String note;
    private UUID saleId;
    protected StockMovementEntity() { }
    StockMovementEntity(StockMovement movement) {
        id = movement.id(); batchId = movement.batchId(); medicineId = movement.medicineId();
        type = movement.type(); quantity = movement.quantity(); balanceAfter = movement.balanceAfter();
        recordedAt = movement.recordedAt(); note = movement.note();
        saleId = movement.saleId();
    }
    StockMovement toDomain() { return new StockMovement(id, batchId, medicineId, type, quantity, balanceAfter, recordedAt, note, saleId); }
}
