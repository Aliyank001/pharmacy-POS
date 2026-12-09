package pk.mediflow.demo;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import pk.mediflow.persistence.WorkUnit;

@RestController
@Profile("portfolio-demo")
@RequestMapping("/api/demo")
public class PortfolioResetController {
    private final PortfolioMedicines medicines;
    private final PortfolioStock stock;
    private final PortfolioSales sales;
    private final PortfolioState state;
    private final DemoController seed;
    private final WorkUnit work;
    private final PortfolioSampleSales samples;
    private final DemoPosService pos;
    public PortfolioResetController(PortfolioMedicines medicines, PortfolioStock stock, PortfolioSales sales,
            PortfolioState state, DemoController seed, WorkUnit work, PortfolioSampleSales samples, DemoPosService pos) {
        this.medicines=medicines; this.stock=stock; this.sales=sales; this.state=state; this.seed=seed; this.work=work;
        this.samples=samples;
        this.pos=pos;
    }
    @PostMapping("/reset")
    public Map<String,String> reset() {
        return work.write(() -> {
            pos.clear(); sales.clear(); stock.clear(); medicines.clear(); state.clear();
            seed.seed();
            samples.seed();
            return Map.of("message", "Your demo workspace has been reset to sample data");
        });
    }
}
