package pk.mediflow.medicines;

import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/medicines")
public class MedicineController {
    private final MedicineService service;

    public MedicineController(MedicineService service) { this.service = service; }

    @GetMapping
    public MedicineService.MedicinePage list(@RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(search, active, page, size);
    }

    @GetMapping("/{id}")
    public Medicine get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping
    public ResponseEntity<Medicine> create(@RequestBody MedicineRequest request) {
        Medicine medicine = service.create(request);
        return ResponseEntity.created(URI.create("/api/medicines/" + medicine.id())).body(medicine);
    }

    @PutMapping("/{id}")
    public Medicine update(@PathVariable UUID id, @RequestBody MedicineRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/deactivate")
    public Medicine deactivate(@PathVariable UUID id) { return service.deactivate(id); }

    @PatchMapping("/{id}/activate")
    public Medicine activate(@PathVariable UUID id) { return service.activate(id); }
}
