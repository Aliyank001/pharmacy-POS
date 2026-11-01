package pk.mediflow.sales;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CheckoutRequest(UUID checkoutId, List<Item> items, BigDecimal cashReceived) {
    public record Item(UUID medicineId, Long quantity) { }
}
