package pk.mediflow.sales;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import pk.mediflow.inventory.*;
import pk.mediflow.medicines.*;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles({"medicine-demo", "test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SaleApiTest {
    @LocalServerPort int port;
    @Autowired MedicineService medicines;
    @Autowired StockService stock;
    private HttpClient client;
    private HttpResponse<String> send(String method,String path,String body) throws Exception {
        if(client==null)client=pk.mediflow.support.TestAuth.login(port);
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).timeout(Duration.ofSeconds(10))
            .header("Content-Type","application/json").header("X-CSRF-TOKEN",pk.mediflow.support.TestAuth.csrf(client,port)).method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    @Test
    void checkoutReceiptHistoryAndRetry() throws Exception {
        UUID medicine = medicines.create(new MedicineRequest("Sale API Test","","10mg","Tablet","")).id();
        stock.add(new StockEntryRequest(medicine,"API",LocalDate.of(2099,12,31),10L,BigDecimal.ONE,new BigDecimal("3.50"),""));
        UUID checkout = UUID.randomUUID();
        String json="""
            {"checkoutId":"%s","items":[{"medicineId":"%s","quantity":2}],"cashReceived":10}
            """.formatted(checkout,medicine);
        var result=send("POST","/api/sales/checkout",json);
        assertThat(result.statusCode()).isEqualTo(201);
        assertThat(result.body()).contains("\"total\":7.00","\"change\":3.00");
        assertThat(send("POST","/api/sales/checkout",json).body()).isEqualTo(result.body());
        assertThat(stock.summary(medicine).totalQuantity()).isEqualTo(8);
        assertThat(send("GET","/api/sales/"+checkout,null).statusCode()).isEqualTo(200);
        assertThat(send("GET","/api/sales",null).body()).contains(checkout.toString());
        assertThat(send("POST","/api/sales/checkout",json.replace("\"quantity\":2","\"quantity\":1.5")).statusCode()).isEqualTo(400);
        assertThat(send("GET","/api/sales?from=2027-01-01&to=2026-01-01",null).statusCode()).isEqualTo(400);
    }
}


