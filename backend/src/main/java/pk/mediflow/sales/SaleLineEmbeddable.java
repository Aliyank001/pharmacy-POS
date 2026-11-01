package pk.mediflow.sales;

import java.math.BigDecimal;
import java.util.UUID;
import jakarta.persistence.*;

@Embeddable
public class SaleLineEmbeddable {
    @Column(nullable = false) private UUID medicineId;
    @Column(nullable = false, length = 150) private String medicineName;
    @Column(nullable = false, length = 60) private String strength;
    @Column(nullable = false) private UUID batchId;
    @Column(nullable = false, length = 60) private String batchNumber;
    @Column(nullable = false) private long quantity;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false, precision = 20, scale = 2) private BigDecimal lineTotal;
    protected SaleLineEmbeddable() { }
    SaleLineEmbeddable(Sale.Line line) {
        medicineId = line.medicineId(); medicineName = line.medicineName(); strength = line.strength();
        batchId = line.batchId(); batchNumber = line.batchNumber(); quantity = line.quantity();
        unitPrice = line.unitPrice(); lineTotal = line.lineTotal();
    }
    Sale.Line toDomain() { return new Sale.Line(medicineId, medicineName, strength, batchId, batchNumber, quantity, unitPrice, lineTotal); }
}
