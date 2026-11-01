package pk.mediflow.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record StockEntryRequest(UUID medicineId, String batchNumber, LocalDate expiryDate,
        Long quantity, BigDecimal purchasePrice, BigDecimal salePrice, String note) { }
