package pk.mediflow.inventory;

import pk.mediflow.persistence.WorkUnit;
import pk.mediflow.persistence.MemoryWorkUnit;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pk.mediflow.medicines.MedicineService;

@Service
public class StockService {
    private final StockRepository repository;
    private final MedicineService medicines;
    private final Clock clock;
    private final WorkUnit work;

    public StockService(StockRepository repository, MedicineService medicines, Clock clock) {
        this(repository, medicines, clock, new MemoryWorkUnit());
    }

    @Autowired
    public StockService(StockRepository repository, MedicineService medicines, Clock clock, WorkUnit work) {
        this.repository = repository;
        this.medicines = medicines;
        this.clock = clock;
        this.work = work;
    }

    public record StockSummary(UUID medicineId, long totalQuantity, long expiredQuantity, long sellableQuantity) { }

    public StockBatch add(StockEntryRequest request) {
        return work.write(() -> addInternal(request));
    }

    private StockBatch addInternal(StockEntryRequest request) {
        if (request == null || request.medicineId() == null) throw bad("medicineId is required");
        if (!medicines.get(request.medicineId()).active()) throw bad("Cannot add stock to an inactive medicine");
        String number = request.batchNumber() == null ? "" : request.batchNumber().trim().toUpperCase(Locale.ROOT);
        if (number.isEmpty() || number.length() > 60) throw bad("batchNumber is required, maximum 60 characters");
        if (request.expiryDate() == null || request.expiryDate().isBefore(LocalDate.now(clock))) {
            throw bad("expiryDate must be today or later");
        }
        if (request.quantity() == null || request.quantity() < 1 || request.quantity() > 1_000_000) {
            throw bad("quantity must be a whole number between 1 and 1000000 base units");
        }
        BigDecimal purchase = price(request.purchasePrice(), "purchasePrice");
        BigDecimal sale = price(request.salePrice(), "salePrice");
        String note = request.note() == null ? "" : request.note().trim();
        if (note.length() > 500) throw bad("note must be at most 500 characters");
        StockBatch existing = repository.batches().stream().filter(b -> b.medicineId().equals(request.medicineId())
            && b.batchNumber().equals(number)).findFirst().orElse(null);
        if (existing != null && (!existing.expiryDate().equals(request.expiryDate())
                || existing.purchasePrice().compareTo(purchase) != 0 || existing.salePrice().compareTo(sale) != 0)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Existing batch has different expiry or prices");
        }
        long balance = (existing == null ? 0 : existing.quantity()) + request.quantity();
        if (balance > 1_000_000_000L) throw bad("Batch quantity cannot exceed 1000000000");
        StockBatch batch = new StockBatch(existing == null ? UUID.randomUUID() : existing.id(),
            request.medicineId(), number, request.expiryDate(), balance, purchase, sale);
        repository.record(batch, new StockMovement(UUID.randomUUID(), batch.id(), batch.medicineId(),
            "MANUAL_STOCK_IN", request.quantity(), balance, clock.instant(), note));
        return batch;
    }

    public List<StockBatch> batches(UUID medicineId) {
        if (medicineId != null) medicines.get(medicineId);
        return repository.batches().stream().filter(b -> medicineId == null || b.medicineId().equals(medicineId))
            .sorted(Comparator.comparing(StockBatch::expiryDate).thenComparing(StockBatch::batchNumber)
                .thenComparing(StockBatch::id)).toList();
    }

    public List<StockMovement> movements(UUID medicineId) {
        if (medicineId != null) medicines.get(medicineId);
        return repository.movements().stream().filter(m -> medicineId == null || m.medicineId().equals(medicineId))
            .sorted(Comparator.comparing(StockMovement::recordedAt).reversed()).toList();
    }

    public StockSummary summary(UUID medicineId) {
        boolean active = medicines.get(medicineId).active();
        List<StockBatch> batches = batches(medicineId);
        long total = batches.stream().mapToLong(StockBatch::quantity).sum();
        long expired = batches.stream().filter(b -> b.expiryDate().isBefore(LocalDate.now(clock)))
            .mapToLong(StockBatch::quantity).sum();
        return new StockSummary(medicineId, total, expired, active ? total - expired : 0);
    }

    /** Joins the checkout transaction so all batch changes and the receipt commit together. */
    public void deduct(Map<UUID, Long> quantities, UUID saleId) {
        work.write(() -> { deductInternal(quantities, saleId); return null; });
    }

    private void deductInternal(Map<UUID, Long> quantities, UUID saleId) {
        var changes = new java.util.ArrayList<StockBatch>();
        for (var entry : quantities.entrySet()) {
            StockBatch batch = repository.batches().stream().filter(b -> b.id().equals(entry.getKey()))
                .findFirst().orElseThrow(() -> bad("Batch not found"));
            if (entry.getValue() == null || entry.getValue() <= 0 || batch.quantity() < entry.getValue()
                    || batch.expiryDate().isBefore(LocalDate.now(clock))) throw bad("Batch is not available for sale");
            changes.add(new StockBatch(batch.id(), batch.medicineId(), batch.batchNumber(), batch.expiryDate(),
                batch.quantity() - entry.getValue(), batch.purchasePrice(), batch.salePrice()));
        }
        for (StockBatch batch : changes) {
            repository.record(batch, new StockMovement(UUID.randomUUID(), batch.id(), batch.medicineId(),
                "SALE", -quantities.get(batch.id()), batch.quantity(), clock.instant(), "Sale " + saleId, saleId));
        }
    }

    private BigDecimal price(BigDecimal value, String field) {
        if (value == null || value.signum() < 0 || value.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw bad(field + " must be between 0 and 99999999.99 PKR");
        }
        try { return value.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException exception) { throw bad(field + " supports at most 2 decimal places"); }
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}

