package pk.mediflow.inventory;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pk.mediflow.medicines.*;
import static org.assertj.core.api.Assertions.*;

class StockServiceTest {
    private MedicineService medicines;
    private StockService stock;
    private InMemoryStockRepository repository;
    private UUID medicineId;
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-19T10:00:00Z"), ZoneId.of("Asia/Karachi"));

    @BeforeEach
    void setup() {
        medicines = new MedicineService(new InMemoryMedicineRepository());
        repository = new InMemoryStockRepository();
        stock = new StockService(repository, medicines, clock);
        medicineId = medicines.create(new MedicineRequest("Test Medicine", "Generic", "500mg", "Tablet", "Demo")).id();
    }

    private StockEntryRequest entry(String batch, LocalDate expiry, long quantity, String purchase) {
        return new StockEntryRequest(medicineId, batch, expiry, quantity,
            new BigDecimal(purchase), new BigDecimal("3.00"), "Opening stock");
    }

    @Test
    void mergesMatchingBatchAndRecordsEveryAddition() {
        var first = stock.add(entry(" b001 ", LocalDate.of(2027, 1, 31), 20, "2.00"));
        var second = stock.add(entry("B001", LocalDate.of(2027, 1, 31), 5, "2"));
        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.quantity()).isEqualTo(25);
        assertThat(stock.batches(medicineId)).hasSize(1);
        assertThat(stock.movements(medicineId)).extracting(StockMovement::quantity).containsExactly(20L, 5L);
        assertThat(stock.summary(medicineId).sellableQuantity()).isEqualTo(25);
    }

    @Test
    void rejectsConflictingBatchWithoutChangingBalanceOrHistory() {
        stock.add(entry("B1", LocalDate.of(2027, 1, 1), 10, "2"));
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2027, 2, 1), 5, "2")))
            .hasMessageContaining("409");
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2027, 1, 1), 5, "2.50")))
            .hasMessageContaining("409");
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(10);
        assertThat(stock.movements(medicineId)).hasSize(1);
    }

    @Test
    void validatesQuantityExpiryMoneyAndMedicine() {
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2026, 10, 18), 1, "2"))).hasMessageContaining("400");
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2027, 1, 1), 0, "2"))).hasMessageContaining("400");
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2027, 1, 1), -1, "2"))).hasMessageContaining("400");
        assertThatThrownBy(() -> stock.add(entry(" ", LocalDate.of(2027, 1, 1), 1, "2"))).hasMessageContaining("400");
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2027, 1, 1), 1, "-1"))).hasMessageContaining("400");
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2027, 1, 1), 1, "2.123"))).hasMessageContaining("400");
        assertThat(stock.movements(medicineId)).isEmpty();
        medicines.deactivate(medicineId);
        assertThatThrownBy(() -> stock.add(entry("B1", LocalDate.of(2027, 1, 1), 1, "2"))).hasMessageContaining("inactive");
    }

    @Test
    void excludesExpiredAndInactiveStockFromSellableBalance() {
        stock.add(entry("TODAY", LocalDate.now(clock), 10, "2"));
        stock.add(entry("FUTURE", LocalDate.of(2027, 1, 1), 5, "2"));
        var tomorrow = new StockService(repository, medicines, Clock.offset(clock, java.time.Duration.ofDays(1)));
        assertThat(tomorrow.summary(medicineId)).isEqualTo(new StockService.StockSummary(medicineId, 15, 10, 5));
        medicines.deactivate(medicineId);
        assertThat(tomorrow.summary(medicineId).sellableQuantity()).isZero();
        assertThat(tomorrow.summary(medicineId).totalQuantity()).isEqualTo(15);
    }

    @Test
    void concurrentAdditionsDoNotLoseQuantities() throws Exception {
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = java.util.stream.IntStream.range(0, 20)
                .<java.util.concurrent.Callable<StockBatch>>mapToObj(i -> () -> stock.add(entry("B1", LocalDate.of(2027, 1, 1), 1, "2")))
                .toList();
            for (var result : executor.invokeAll(tasks)) result.get();
        }
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(20);
        assertThat(stock.batches(medicineId)).hasSize(1);
        assertThat(stock.movements(medicineId)).hasSize(20);
    }
}
