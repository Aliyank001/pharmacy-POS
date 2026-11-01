package pk.mediflow.demo;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import pk.mediflow.inventory.StockService;
import pk.mediflow.medicines.MedicineService;
import pk.mediflow.persistence.WorkUnit;
import pk.mediflow.sales.*;

/** Fixtures use the real Java checkout rules, including stock deductions. */
@Component
@Profile("portfolio-demo")
public class PortfolioSampleSales {
    private final PortfolioSales sales;
    private final PortfolioStock stock;
    private final MedicineService medicines;
    private final Clock clock;
    private final WorkUnit work;
    public PortfolioSampleSales(PortfolioSales sales, PortfolioStock stock, MedicineService medicines, Clock clock, WorkUnit work) {
        this.sales=sales; this.stock=stock; this.medicines=medicines; this.clock=clock; this.work=work;
    }
    public void seed() {
        String[] names={"Panadol", "Brufen", "Risek", "ORS", "Vitamin C"};
        int[] days={0,0,1,2,4};
        var catalog=medicines.list(null,true,0,100).content();
        var now=clock.instant();
        var start=LocalDate.now(clock.withZone(ZoneId.of("Asia/Karachi"))).atStartOfDay(ZoneId.of("Asia/Karachi")).toInstant();
        for (int i=0;i<names.length;i++) {
            String name=names[i];
            var medicine=catalog.stream().filter(m->m.name().equalsIgnoreCase(name)).findFirst().orElseThrow();
            Instant time=days[i]==0 ? now.minusSeconds(Math.min(60L*(i+1),Duration.between(start,now).getSeconds())) : now.minus(Duration.ofDays(days[i]));
            Clock fixtureClock=Clock.fixed(time,ZoneId.of("Asia/Karachi"));
            var fixtureStock=new StockService(stock,medicines,fixtureClock,work);
            new SaleService(sales,fixtureStock,medicines,fixtureClock,work).checkout(new CheckoutRequest(
                UUID.randomUUID(),List.of(new CheckoutRequest.Item(medicine.id(),(long)(i+2))),new BigDecimal("1000.00")));
        }
    }
}
