package pk.mediflow.sales;

import java.util.UUID;
import jakarta.persistence.*;

@Embeddable
public class CartItemEmbeddable {
    @Column(nullable = false) private UUID medicineId;
    @Column(nullable = false) private long quantity;
    protected CartItemEmbeddable() { }
    CartItemEmbeddable(CheckoutRequest.Item item) { medicineId = item.medicineId(); quantity = item.quantity(); }
    CheckoutRequest.Item toDomain() { return new CheckoutRequest.Item(medicineId, quantity); }
}
