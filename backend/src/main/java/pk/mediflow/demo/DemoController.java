package pk.mediflow.demo;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import pk.mediflow.medicines.*;
import pk.mediflow.inventory.*;
import pk.mediflow.persistence.WorkUnit;

@Profile({"medicine-demo", "portfolio-demo", "database-it"})
@RestController
@RequestMapping("/api/demo")
public class DemoController {
    private final MedicineService medicines;
    private final StockService stock;
    private final Clock clock;
    private final DemoState state;
    private final WorkUnit work;
    public DemoController(MedicineService medicines, StockService stock, Clock clock, DemoState state, WorkUnit work) {
        this.medicines = medicines; this.stock = stock; this.clock = clock;
        this.state = state; this.work = work;
    }
    @PostMapping("/seed")
    public Map<String, String> seed() {
        return work.write(this::seedInternal);
    }

    private Map<String, String> seedInternal() {
        if (state.loaded()) return Map.of("message", "Sample data is already loaded");
        String[][] samples = {
            {"Panadol", "Paracetamol", "500mg", "Tablet", "3.00"},
            {"Brufen", "Ibuprofen", "400mg", "Tablet", "8.00"},
            {"Augmentin", "Amoxicillin / Clavulanate", "625mg", "Tablet", "65.00"},
            {"Risek", "Omeprazole", "20mg", "Capsule", "18.00"},
            {"Calpol", "Paracetamol", "120mg/5ml", "Bottle", "175.00"},
            {"Cetrizine", "Cetirizine", "10mg", "Tablet", "6.00"},
            {"ORS", "Oral rehydration salts", "1 sachet", "Sachet", "35.00"},
            {"Vitamin C", "Ascorbic acid", "500mg", "Tablet", "12.00"}
        };
        int index = 0;
        for (var sample : samples) {
            var medicine = medicines.create(new MedicineRequest(sample[0], sample[1], sample[2], sample[3], "Sample manufacturer"));
            BigDecimal price = new BigDecimal(sample[4]);
            stock.add(new StockEntryRequest(medicine.id(), "DEMO-" + (++index), LocalDate.now(clock).plusDays(index == 1 ? 25 : 180 + index),
                index == 6 ? 8L : 100L, price.multiply(new BigDecimal("0.80")), price, "Sample stock for local testing"));
        }
        state.markLoaded();
        return Map.of("message", "8 sample medicines and batches loaded");
    }
}


