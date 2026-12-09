package pk.mediflow.demo;

import java.time.LocalDate;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import pk.mediflow.inventory.StockBatch;

@RestController
@Profile("portfolio-demo")
@RequestMapping("/api/demo/pos")
public class DemoPosController {
    private final DemoPosService service;
    public DemoPosController(DemoPosService service) { this.service=service; }
    @GetMapping("/returns") public List<DemoPosService.Refund> returns() { return service.refunds(); }
    @PostMapping("/sales/{id}/returns") public DemoPosService.Refund refund(@PathVariable UUID id,@RequestBody DemoPosService.ReturnRequest request) { return service.refund(id,request); }
    @PostMapping("/adjustments") public StockBatch adjust(@RequestBody DemoPosService.Adjustment request) { return service.adjust(request); }
    @GetMapping("/report") public DemoPosService.Report report(@RequestParam LocalDate from,@RequestParam LocalDate to) { return service.report(from,to); }
    @GetMapping(value="/report.csv",produces="text/csv") public ResponseEntity<String> csv(@RequestParam LocalDate from,@RequestParam LocalDate to) {
        var report=service.report(from,to);
        var text=new StringBuilder("Date,Gross sales PKR,Refunds PKR,Net sales PKR\r\n");
        for(var day:report.daily()) text.append(day.date()).append(',').append(day.grossSales().toPlainString()).append(',')
            .append(day.refunds().toPlainString()).append(',').append(day.netSales().toPlainString()).append("\r\n");
        text.append("TOTAL,").append(report.grossSales().toPlainString()).append(',').append(report.refundTotal().toPlainString()).append(',').append(report.netSales().toPlainString()).append("\r\n");
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=mediflow-sales.csv")
            .header(HttpHeaders.CACHE_CONTROL,"no-store").body(text.toString());
    }
}
