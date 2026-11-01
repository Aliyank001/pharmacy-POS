package pk.mediflow.sales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Sale(UUID id, String invoiceNumber, Instant createdAt, List<Line> lines,
        BigDecimal total, BigDecimal cashReceived, BigDecimal change) {
    public record Line(UUID medicineId, String medicineName, String strength, UUID batchId,
        String batchNumber, long quantity, BigDecimal unitPrice, BigDecimal lineTotal) { }
}
