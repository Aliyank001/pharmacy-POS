package pk.mediflow.inventory;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stock")
public class StockController {
    private final StockService service;
    public StockController(StockService service) { this.service = service; }

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public StockBatch add(@RequestBody StockEntryRequest request) { return service.add(request); }

    @GetMapping("/batches")
    public List<StockBatch> batches(@RequestParam(required = false) UUID medicineId) {
        return service.batches(medicineId);
    }

    @GetMapping("/movements")
    public List<StockMovement> movements(@RequestParam(required = false) UUID medicineId) {
        return service.movements(medicineId);
    }

    @GetMapping("/summary/{medicineId}")
    public StockService.StockSummary summary(@PathVariable UUID medicineId) { return service.summary(medicineId); }
}
