package pk.mediflow.demo;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;
import org.springframework.web.server.ResponseStatusException;
import pk.mediflow.inventory.*;
import pk.mediflow.persistence.WorkUnit;
import pk.mediflow.sales.*;

/** Disposable POS ledger. Original bills remain immutable after refunds. */
@Service
@Profile("portfolio-demo")
@SessionScope
public class DemoPosService {
    public record ReturnItem(UUID batchId, Long quantity) { }
    public record ReturnRequest(UUID requestId, String reason, boolean restock, List<ReturnItem> items) { }
    public record ReturnLine(UUID batchId, String medicineName, long quantity, BigDecimal unitPrice, BigDecimal total) { }
    public record Refund(UUID id, UUID saleId, String invoiceNumber, Instant createdAt, String reason,
            boolean restocked, List<ReturnLine> lines, BigDecimal total) { }
    public record Adjustment(UUID requestId, UUID batchId, Long quantity, String reason) { }
    public record Report(LocalDate from, LocalDate to, int bills, long unitsSold, BigDecimal grossSales,
            int refunds, long unitsReturned, BigDecimal refundTotal, BigDecimal netSales, List<Daily> daily) { }
    public record Daily(LocalDate date, BigDecimal grossSales, BigDecimal refunds, BigDecimal netSales) { }
    private record SavedReturn(UUID saleId, ReturnRequest request, Refund refund) { }
    private record SavedAdjustment(Adjustment request, StockBatch batch) { }
    private final Map<UUID,SavedReturn> returns=new LinkedHashMap<>();
    private final Map<UUID,SavedAdjustment> adjustments=new HashMap<>();
    private final SaleService sales;
    private final PortfolioStock stock;
    private final WorkUnit work;
    private final Clock clock;
    private static final ZoneId ZONE=ZoneId.of("Asia/Karachi");
    public DemoPosService(SaleService sales, PortfolioStock stock, WorkUnit work, Clock clock) {
        this.sales=sales; this.stock=stock; this.work=work; this.clock=clock;
    }
    public void clear() { work.write(()->{returns.clear();adjustments.clear();return null;}); }
    public List<Refund> refunds() {
        return work.write(()->returns.values().stream().map(SavedReturn::refund)
            .sorted(Comparator.comparing(Refund::createdAt).reversed()).toList());
    }
    public Refund refund(UUID saleId, ReturnRequest input) {
        return work.write(()->{
            if(input==null||input.requestId()==null||input.items()==null||input.items().isEmpty()||input.items().size()>100||input.items().stream().anyMatch(Objects::isNull))
                throw bad("Provide a requestId and 1-100 return items");
            String reason=reason(input.reason());
            var request=new ReturnRequest(input.requestId(),reason,input.restock(),List.copyOf(input.items()));
            var saved=returns.get(request.requestId());
            if(saved!=null) {
                if(!saved.saleId().equals(saleId)||!saved.request().equals(request)) throw conflict("Return request ID already used for another refund");
                return saved.refund();
            }
            Sale sale=sales.get(saleId);
            Set<UUID> seen=new HashSet<>();
            List<ReturnLine> lines=new ArrayList<>();
            List<StockBatch> changes=new ArrayList<>();
            BigDecimal total=new BigDecimal("0.00");
            // Validate the entire return before changing any batch or ledger entry.
            for(var item:request.items()) {
                if(item==null||item.batchId()==null||item.quantity()==null||item.quantity()<1||!seen.add(item.batchId()))
                    throw bad("Use unique batch IDs and positive whole quantities");
                var line=sale.lines().stream().filter(l->l.batchId().equals(item.batchId())).findFirst()
                    .orElseThrow(()->bad("Return item was not in this bill"));
                long returned=returns.values().stream().map(SavedReturn::refund).filter(r->r.saleId().equals(saleId))
                    .flatMap(r->r.lines().stream()).filter(l->l.batchId().equals(item.batchId())).mapToLong(ReturnLine::quantity).sum();
                if(item.quantity()>line.quantity()-returned) throw bad("Return exceeds remaining sold quantity for "+line.medicineName());
                var amount=line.unitPrice().multiply(BigDecimal.valueOf(item.quantity()));
                lines.add(new ReturnLine(line.batchId(),line.medicineName(),item.quantity(),line.unitPrice(),amount));
                total=total.add(amount);
                if(request.restock()) {
                    var batch=batch(item.batchId());
                    if(batch.expiryDate().isBefore(LocalDate.now(clock.withZone(ZONE)))) throw bad("Expired returned stock cannot be restocked");
                    if(batch.quantity()+item.quantity()>1_000_000_000L) throw bad("Batch quantity limit exceeded");
                    changes.add(new StockBatch(batch.id(),batch.medicineId(),batch.batchNumber(),batch.expiryDate(),
                        batch.quantity()+item.quantity(),batch.purchasePrice(),batch.salePrice()));
                }
            }
            var refund=new Refund(request.requestId(),sale.id(),sale.invoiceNumber(),clock.instant(),reason,
                request.restock(),List.copyOf(lines),total);
            for(var batch:changes) {
                long quantity=lines.stream().filter(l->l.batchId().equals(batch.id())).findFirst().orElseThrow().quantity();
                stock.record(batch,new StockMovement(UUID.randomUUID(),batch.id(),batch.medicineId(),"SALE_RETURN",
                    quantity,batch.quantity(),clock.instant(),"Refund "+refund.id()+": "+reason,sale.id()));
            }
            returns.put(refund.id(),new SavedReturn(saleId,request,refund));
            return refund;
        });
    }
    public StockBatch adjust(Adjustment input) {
        return work.write(()->{
            if(input==null||input.requestId()==null||input.batchId()==null||input.quantity()==null||input.quantity()<0||input.quantity()>1_000_000_000L)
                throw bad("Provide requestId, batchId and counted quantity between 0 and 1000000000");
            var request=new Adjustment(input.requestId(),input.batchId(),input.quantity(),reason(input.reason()));
            var saved=adjustments.get(request.requestId());
            if(saved!=null) {
                if(!saved.request().equals(request)) throw conflict("Adjustment request ID already used");
                return saved.batch();
            }
            var old=batch(request.batchId());
            long delta=request.quantity()-old.quantity();
            if(delta==0) throw bad("Counted quantity is unchanged");
            var updated=new StockBatch(old.id(),old.medicineId(),old.batchNumber(),old.expiryDate(),request.quantity(),old.purchasePrice(),old.salePrice());
            stock.record(updated,new StockMovement(UUID.randomUUID(),old.id(),old.medicineId(),"STOCK_ADJUSTMENT",delta,updated.quantity(),clock.instant(),request.reason()));
            adjustments.put(request.requestId(),new SavedAdjustment(request,updated));
            return updated;
        });
    }
    public Report report(LocalDate from, LocalDate to) {
        if(from==null||to==null||from.isAfter(to)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>366)
            throw bad("Choose a valid date range of at most 367 days");
        return work.write(()->{
            var bills=sales.list(from,to);
            var refunds=refunds().stream().filter(r->{var date=r.createdAt().atZone(ZONE).toLocalDate();return !date.isBefore(from)&&!date.isAfter(to);}).toList();
            BigDecimal gross=bills.stream().map(Sale::total).reduce(new BigDecimal("0.00"),BigDecimal::add);
            BigDecimal refunded=refunds.stream().map(Refund::total).reduce(new BigDecimal("0.00"),BigDecimal::add);
            var daily=from.datesUntil(to.plusDays(1)).map(date->{
                var g=bills.stream().filter(b->b.createdAt().atZone(ZONE).toLocalDate().equals(date)).map(Sale::total).reduce(BigDecimal.ZERO,BigDecimal::add);
                var r=refunds.stream().filter(b->b.createdAt().atZone(ZONE).toLocalDate().equals(date)).map(Refund::total).reduce(BigDecimal.ZERO,BigDecimal::add);
                return new Daily(date,g,r,g.subtract(r));
            }).toList();
            return new Report(from,to,bills.size(),bills.stream().flatMap(b->b.lines().stream()).mapToLong(Sale.Line::quantity).sum(),gross,
                refunds.size(),refunds.stream().flatMap(r->r.lines().stream()).mapToLong(ReturnLine::quantity).sum(),refunded,gross.subtract(refunded),daily);
        });
    }
    private StockBatch batch(UUID id) { return stock.batches().stream().filter(b->b.id().equals(id)).findFirst().orElseThrow(()->bad("Batch not found")); }
    private String reason(String text) { if(text==null||text.isBlank()||text.trim().length()>200) throw bad("A reason of 1-200 characters is required");return text.trim(); }
    private ResponseStatusException bad(String text) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,text); }
    private ResponseStatusException conflict(String text) { return new ResponseStatusException(HttpStatus.CONFLICT,text); }
}
