package pk.mediflow.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record StockBatch(UUID id, UUID medicineId, String batchNumber, LocalDate expiryDate,
        long quantity, BigDecimal purchasePrice, BigDecimal salePrice) { }
