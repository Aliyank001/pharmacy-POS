package pk.mediflow.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "stock_batches")
public class StockBatchEntity {
    @Id private UUID id;
    @Column(nullable = false) private UUID medicineId;
    @Column(nullable = false, length = 60) private String batchNumber;
    @Column(nullable = false) private LocalDate expiryDate;
    @Column(nullable = false) private long quantity;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal purchasePrice;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal salePrice;
    protected StockBatchEntity() { }
    StockBatchEntity(StockBatch batch) {
        id = batch.id(); medicineId = batch.medicineId(); batchNumber = batch.batchNumber();
        expiryDate = batch.expiryDate(); quantity = batch.quantity();
        purchasePrice = batch.purchasePrice(); salePrice = batch.salePrice();
    }
    StockBatch toDomain() { return new StockBatch(id, medicineId, batchNumber, expiryDate, quantity, purchasePrice, salePrice); }
}
