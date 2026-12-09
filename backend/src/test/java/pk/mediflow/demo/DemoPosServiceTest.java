package pk.mediflow.demo;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pk.mediflow.inventory.*;
import pk.mediflow.medicines.*;
import pk.mediflow.persistence.MemoryWorkUnit;
import pk.mediflow.sales.*;
import static org.assertj.core.api.Assertions.*;

class DemoPosServiceTest {
    private final Clock clock=Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"),ZoneId.of("Asia/Karachi"));
    private final LocalDate day=LocalDate.of(2026,12,8);
    private PortfolioStock repository;
    private StockService stock;
    private SaleService sales;
    private DemoPosService pos;
    private Sale sale;
    private UUID medicineId,batchId;
    @BeforeEach void setup() {
        var work=new MemoryWorkUnit();
        var medicines=new MedicineService(new PortfolioMedicines(),work);
        repository=new PortfolioStock();
        stock=new StockService(repository,medicines,clock,work);
        sales=new SaleService(new PortfolioSales(),stock,medicines,clock,work);
        pos=new DemoPosService(sales,repository,work,clock);
        medicineId=medicines.create(new MedicineRequest("Test","","500mg","Tablet","")).id();
        batchId=stock.add(new StockEntryRequest(medicineId,"B-1",day.plusDays(5),10L,new BigDecimal("2"),new BigDecimal("5"),"Opening")).id();
        sale=sales.checkout(new CheckoutRequest(UUID.randomUUID(),List.of(new CheckoutRequest.Item(medicineId,4L)),new BigDecimal("50")));
    }
    DemoPosService.ReturnRequest request(long qty,boolean restock) {
        return new DemoPosService.ReturnRequest(UUID.randomUUID(),"Customer return",restock,List.of(new DemoPosService.ReturnItem(batchId,qty)));
    }
    @Test void partialReturnUsesOriginalPriceAndRetriesDoNotRestockTwice() {
        var request=request(2,true);
        var refund=pos.refund(sale.id(),request);
        assertThat(refund.total()).isEqualByComparingTo("10.00");
        assertThat(pos.refund(sale.id(),request)).isEqualTo(refund);
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(8);
        assertThat(pos.refunds()).hasSize(1);
        assertThat(stock.movements(medicineId).stream().filter(m->m.type().equals("SALE_RETURN"))).hasSize(1);
        assertThat(sales.get(sale.id())).isEqualTo(sale);
        assertThatThrownBy(()->pos.refund(sale.id(),new DemoPosService.ReturnRequest(request.requestId(),"Changed",true,request.items()))).hasMessageContaining("409");
        assertThatThrownBy(()->pos.refund(sale.id(),request(3,true))).hasMessageContaining("remaining sold quantity");
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(8);
    }
    @Test void refundWithoutRestockAndDailyNetReportRemainConsistent() {
        pos.refund(sale.id(),request(1,false));
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(6);
        var report=pos.report(day,day);
        assertThat(report.bills()).isEqualTo(1);
        assertThat(report.grossSales()).isEqualByComparingTo("20");
        assertThat(report.refundTotal()).isEqualByComparingTo("5");
        assertThat(report.netSales()).isEqualByComparingTo("15");
        assertThat(report.unitsReturned()).isEqualTo(1);
        assertThat(report.daily().getFirst().netSales()).isEqualByComparingTo("15");
        assertThatThrownBy(()->pos.report(day,day.minusDays(1))).hasMessageContaining("date range");
        pos.clear();
        assertThat(pos.refunds()).isEmpty();
    }
    @Test void invalidMultiItemReturnDoesNotPartiallyChangeStock() {
        var request=new DemoPosService.ReturnRequest(UUID.randomUUID(),"Test",true,List.of(
            new DemoPosService.ReturnItem(batchId,1L),new DemoPosService.ReturnItem(UUID.randomUUID(),1L)));
        assertThatThrownBy(()->pos.refund(sale.id(),request)).hasMessageContaining("not in this bill");
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(6);
        assertThat(pos.refunds()).isEmpty();
        var nullItem=new DemoPosService.ReturnRequest(UUID.randomUUID(),"Test",true,Arrays.asList((DemoPosService.ReturnItem)null));
        assertThatThrownBy(()->pos.refund(sale.id(),nullItem)).hasMessageContaining("400");
    }
    @Test void expiredReturnCanBeRefundedButCannotBeRestocked() {
        var b=repository.batches().getFirst();
        repository.record(new StockBatch(b.id(),b.medicineId(),b.batchNumber(),day.minusDays(1),b.quantity(),b.purchasePrice(),b.salePrice()),
            new StockMovement(UUID.randomUUID(),b.id(),b.medicineId(),"TEST",0,b.quantity(),clock.instant(),"Advance expiry for test"));
        assertThatThrownBy(()->pos.refund(sale.id(),request(1,true))).hasMessageContaining("Expired");
        assertThat(pos.refunds()).isEmpty();
        assertThat(pos.refund(sale.id(),request(1,false)).total()).isEqualByComparingTo("5");
    }
    @Test void stockCorrectionRequiresReasonAndSupportsSafeRetry() {
        var request=new DemoPosService.Adjustment(UUID.randomUUID(),batchId,3L,"Damaged units removed");
        assertThat(pos.adjust(request).quantity()).isEqualTo(3);
        assertThat(pos.adjust(request).quantity()).isEqualTo(3);
        assertThat(stock.movements(medicineId).stream().filter(m->m.type().equals("STOCK_ADJUSTMENT")))
            .extracting(StockMovement::quantity).containsExactly(-3L);
        assertThatThrownBy(()->pos.adjust(new DemoPosService.Adjustment(UUID.randomUUID(),batchId,-1L,"Count"))).hasMessageContaining("400");
        assertThatThrownBy(()->pos.adjust(new DemoPosService.Adjustment(UUID.randomUUID(),batchId,5L,""))).hasMessageContaining("reason");
        assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(3);
    }
    @Test void simultaneousReturnsCannotExceedSoldQuantity() throws Exception {
        try(var executor=Executors.newFixedThreadPool(2)) {
            List<Callable<Boolean>> calls=List.of(()->tryReturn(),()->tryReturn());
            var results=executor.invokeAll(calls);
            int successes=0;for(var result:results)if(result.get())successes++;
            assertThat(successes).isEqualTo(1);
            assertThat(pos.refunds()).hasSize(1);
            assertThat(stock.summary(medicineId).totalQuantity()).isEqualTo(10);
        }
    }
    private boolean tryReturn() { try {pos.refund(sale.id(),request(4,true));return true;}catch(org.springframework.web.server.ResponseStatusException exception){return false;} }
}
