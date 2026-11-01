package pk.mediflow.sales;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sales")
public class SaleController {
    private final SaleService service;
    public SaleController(SaleService service) { this.service = service; }
    @PostMapping("/checkout")
    public ResponseEntity<Sale> checkout(@RequestBody CheckoutRequest request) {
        Sale sale = service.checkout(request);
        return ResponseEntity.created(URI.create("/api/sales/" + sale.id())).body(sale);
    }
    @GetMapping
    public List<Sale> list(@RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return service.list(from, to);
    }
    @GetMapping("/{id}")
    public Sale get(@PathVariable UUID id) { return service.get(id); }
}
