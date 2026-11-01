package pk.mediflow.sales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "sales")
public class SaleEntity {
    @Id private UUID id;
    @Column(nullable = false, length = 50) private String invoiceNumber;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false, precision = 20, scale = 2) private BigDecimal total;
    @Column(nullable = false, precision = 20, scale = 2) private BigDecimal cashReceived;
    @Column(name = "change_amount", nullable = false, precision = 20, scale = 2) private BigDecimal change;
    @ElementCollection
    @CollectionTable(name = "sale_lines", joinColumns = @JoinColumn(name = "sale_id"))
    @OrderColumn(name = "line_position")
    private List<SaleLineEmbeddable> lines = new ArrayList<>();
    @ElementCollection
    @CollectionTable(name = "sale_cart_items", joinColumns = @JoinColumn(name = "sale_id"))
    @OrderColumn(name = "item_position")
    private List<CartItemEmbeddable> items = new ArrayList<>();
    protected SaleEntity() { }
    SaleEntity(Sale sale, CheckoutRequest request) {
        id = sale.id(); invoiceNumber = sale.invoiceNumber(); createdAt = sale.createdAt();
        total = sale.total(); cashReceived = sale.cashReceived(); change = sale.change();
        lines = new ArrayList<>(sale.lines().stream().map(SaleLineEmbeddable::new).toList());
        items = new ArrayList<>(request.items().stream().map(CartItemEmbeddable::new).toList());
    }
    Sale toDomain() { return new Sale(id, invoiceNumber, createdAt, lines.stream().map(SaleLineEmbeddable::toDomain).toList(), total, cashReceived, change); }
    CheckoutRequest toRequest() { return new CheckoutRequest(id, items.stream().map(CartItemEmbeddable::toDomain).toList(), cashReceived); }
}
