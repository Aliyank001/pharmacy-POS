package pk.mediflow.sales;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pk.mediflow.inventory.*;
import pk.mediflow.medicines.*;
import static org.assertj.core.api.Assertions.*;

class SaleServiceTest {
    private MedicineService medicines;
    private StockService stock;
    private SaleService sales;
    private UUID medicineId;
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-19T10:00:00Z"), ZoneId.of("Asia/Karachi"));

    @BeforeEach
    void setup() {
        medicines = new MedicineService(new InMemoryMedicineRepository());
        stock = new StockService(new InMemoryStockRepository(), medicines, clock);
        sales = new SaleService(new InMemorySaleRepository(), stock, medicines, clock);
        medicineId = medicines.create(new MedicineRequest("Billing Test", "", "500mg", "Tablet", "")).id();
        add("LATE", LocalDate.of(2027, 12, 31), 10, "5.00");
        add("EARLY", LocalDate.of(2026, 12, 31), 3, "3.00");
    }
    private void add(String batch, LocalDate expiry, long quantity, String price) {
        stock.add(new StockEntryRequest(medicineId, batch, expiry, quantity, new BigDecimal("2.00"), new BigDecimal(price), "Test"));
    }
    private CheckoutRequest request(long quantity, String cash) {
        return new CheckoutRequest(UUID.randomUUID(), List.of(new CheckoutRequest.Item(medicineId, quantity)), new BigDecimal(cash));
    }
    @Test
    void allocatesEarliestExpiryAndCalculatesAuthoritativeTotals() {
        var sale = sales.checkout(request(5, "50"));
        assertThat(sale.total()).isEqualByComparingTo("19.00");
        assertThat(sale.change()).isEqualByComparingTo("31.00");
        assertThat(sale.lines()).extracting(Sale.Line::batchNumber).containsExactly("EARLY", "LATE");
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(8);
        assertThat(stock.movements(medicineId).stream().filter(m -> m.type().equals("SALE")))
            .extracting(StockMovement::quantity).containsExactly(-3L, -2L);
        assertThat(sales.get(sale.id())).isEqualTo(sale);
        assertThat(sales.list(LocalDate.of(2026,10,19), LocalDate.of(2026,10,19))).hasSize(1);
        assertThat(sales.list(LocalDate.of(2026,10,20), null)).isEmpty();
    }
    @Test
    void rejectsInsufficientCashAndStockWithoutPartialWrites() {
        assertThatThrownBy(() -> sales.checkout(request(2, "1"))).hasMessageContaining("Cash received");
        UUID missingStock = medicines.create(new MedicineRequest("No Stock", "", "1mg", "Tablet", "")).id();
        var cart = new CheckoutRequest(UUID.randomUUID(), List.of(new CheckoutRequest.Item(medicineId, 1L), new CheckoutRequest.Item(missingStock,1L)),new BigDecimal("100"));
        assertThatThrownBy(() -> sales.checkout(cart)).hasMessageContaining("Insufficient");
        assertThatThrownBy(() -> sales.checkout(request(14,"1000"))).hasMessageContaining("Insufficient");
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(13);
        assertThat(stock.movements(medicineId)).hasSize(2);
        assertThat(sales.list(null,null)).isEmpty();
    }
    @Test
    void retryIsIdempotentAndChangedPayloadIsRejected() {
        var request = request(1,"10.0");
        var first = sales.checkout(request);
        assertThat(sales.checkout(new CheckoutRequest(request.checkoutId(),request.items(),new BigDecimal("10.00")))).isEqualTo(first);
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(12);
        assertThat(sales.list(null,null)).hasSize(1);
        assertThatThrownBy(() -> sales.checkout(new CheckoutRequest(request.checkoutId(), List.of(new CheckoutRequest.Item(medicineId,2L)),request.cashReceived()))).hasMessageContaining("409");
    }
    @Test
    void expiredAndInactiveStockCannotBeSold() {
        var tomorrow = Clock.offset(clock,Duration.ofDays(1));
        // Same repository is needed when the date moves forward.
        var repo = new InMemoryStockRepository();
        var initial = new StockService(repo,medicines,clock);
        initial.add(new StockEntryRequest(medicineId,"TODAY",LocalDate.now(clock),2L,BigDecimal.ONE,BigDecimal.TEN,""));
        var advanced = new StockService(repo,medicines,tomorrow);
        var nextDaySales = new SaleService(new InMemorySaleRepository(),advanced,medicines,tomorrow);
        assertThatThrownBy(() -> nextDaySales.checkout(request(1,"100"))).hasMessageContaining("Insufficient");
        medicines.deactivate(medicineId);
        assertThatThrownBy(() -> sales.checkout(request(1,"100"))).hasMessageContaining("inactive");
    }
    @Test
    void competingCheckoutsCannotOversell() throws Exception {
        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = executor.invokeAll(List.<java.util.concurrent.Callable<Boolean>>of(
                () -> attempt(10), () -> attempt(10)));
            assertThat(results.stream().map(f -> {try{return f.get();}catch(Exception e){throw new RuntimeException(e);}}).filter(Boolean::booleanValue).count()).isEqualTo(1);
        }
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(3);
        assertThat(sales.list(null,null)).hasSize(1);
    }
    private boolean attempt(long quantity) {
        try {sales.checkout(request(quantity,"1000"));return true;}
        catch(org.springframework.web.server.ResponseStatusException e) {return false;}
    }
    @Test
    void rejectsDuplicateItemsAndFractionalCash() {
        var item = new CheckoutRequest.Item(medicineId,1L);
        assertThatThrownBy(() -> sales.checkout(new CheckoutRequest(UUID.randomUUID(),List.of(item,item),new BigDecimal("100")))).hasMessageContaining("unique");
        assertThatThrownBy(() -> sales.checkout(request(1,"10.123"))).hasMessageContaining("2 decimals");
        assertThatThrownBy(() -> sales.checkout(request(0,"100"))).hasMessageContaining("quantities");
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(13);
    }
}
