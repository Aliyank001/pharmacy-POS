package pk.mediflow.sales;

import pk.mediflow.persistence.WorkUnit;
import pk.mediflow.persistence.MemoryWorkUnit;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pk.mediflow.inventory.StockService;
import pk.mediflow.medicines.MedicineService;

@Service
public class SaleService {
    private final SaleRepository repository;
    private final StockService stock;
    private final MedicineService medicines;
    private final Clock clock;
    private final WorkUnit work;

    public SaleService(SaleRepository repository, StockService stock, MedicineService medicines, Clock clock) {
        this(repository, stock, medicines, clock, new MemoryWorkUnit());
    }

    @Autowired
    public SaleService(SaleRepository repository, StockService stock, MedicineService medicines, Clock clock, WorkUnit work) {
        this.repository = repository; this.stock = stock; this.medicines = medicines; this.clock = clock;
        this.work = work;
    }

    public Sale checkout(CheckoutRequest request) {
        return work.write(() -> checkoutInternal(request));
    }

    private Sale checkoutInternal(CheckoutRequest request) {
        if (request == null || request.checkoutId() == null || request.items() == null
                || request.items().isEmpty() || request.items().size() > 100) throw bad("Provide checkoutId and 1-100 cart items");
        BigDecimal cash;
        try {
            cash = request.cashReceived().setScale(2, RoundingMode.UNNECESSARY);
            if (cash.signum() < 0 || cash.compareTo(new BigDecimal("999999999999.99")) > 0) throw bad("Invalid cash amount");
        } catch (NullPointerException | ArithmeticException exception) { throw bad("Provide cashReceived with up to 2 decimals"); }
        if (request.items().stream().anyMatch(Objects::isNull)) throw bad("Invalid cart item");
        CheckoutRequest normalized = new CheckoutRequest(request.checkoutId(), List.copyOf(request.items()), cash);
        // The WorkUnit database lock covers validation, allocation, deductions and the receipt.
            var previous = repository.request(request.checkoutId());
            if (previous.isPresent()) {
                if (!previous.get().equals(normalized)) throw new ResponseStatusException(HttpStatus.CONFLICT, "checkoutId was used for a different cart");
                return get(request.checkoutId());
            }
            Set<UUID> seen = new HashSet<>();
            List<Sale.Line> lines = new ArrayList<>();
            Map<UUID, Long> deductions = new LinkedHashMap<>();
            BigDecimal total = new BigDecimal("0.00");
            for (var item : normalized.items()) {
                if (item.medicineId() == null || item.quantity() == null || item.quantity() < 1
                        || item.quantity() > 1_000_000 || !seen.add(item.medicineId())) throw bad("Use unique medicine IDs and quantities between 1 and 1000000");
                var medicine = medicines.get(item.medicineId());
                if (!medicine.active()) throw bad(medicine.name() + " is inactive");
                long remaining = item.quantity();
                for (var batch : stock.batches(item.medicineId())) {
                    if (batch.expiryDate().isBefore(LocalDate.now(clock)) || batch.quantity() == 0) continue;
                    long allocated = Math.min(remaining, batch.quantity());
                    BigDecimal lineTotal = batch.salePrice().multiply(BigDecimal.valueOf(allocated));
                    lines.add(new Sale.Line(medicine.id(), medicine.name(), medicine.strength(), batch.id(),
                        batch.batchNumber(), allocated, batch.salePrice(), lineTotal));
                    deductions.put(batch.id(), allocated);
                    total = total.add(lineTotal);
                    remaining -= allocated;
                    if (remaining == 0) break;
                }
                if (remaining != 0) throw bad("Insufficient sellable stock for " + medicine.name());
            }
            if (cash.compareTo(total) < 0) throw bad("Cash received is less than the total: " + total);
            UUID id = request.checkoutId();
            Sale sale = new Sale(id, "MF-" + id.toString().toUpperCase(Locale.ROOT), clock.instant(),
                List.copyOf(lines), total, cash, cash.subtract(total));
            stock.deduct(deductions, id);
            repository.save(sale, normalized);
            return sale;
    }

    public Sale get(UUID id) {
            return repository.find(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sale not found"));
    }

    public List<Sale> list(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) throw bad("from must not be after to");
            return repository.findAll().stream().filter(s -> {
                LocalDate date = s.createdAt().atZone(ZoneId.of("Asia/Karachi")).toLocalDate();
                return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
            }).sorted(Comparator.comparing(Sale::createdAt).reversed()).toList();
    }

    private ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}

