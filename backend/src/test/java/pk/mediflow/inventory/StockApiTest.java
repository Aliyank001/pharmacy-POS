package pk.mediflow.inventory;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import pk.mediflow.medicines.*;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles({"medicine-demo", "test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StockApiTest {
    @LocalServerPort int port;
    @Autowired MedicineService medicines;
    private HttpClient client;

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        if(client==null)client=pk.mediflow.support.TestAuth.login(port);
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json").header("X-CSRF-TOKEN",pk.mediflow.support.TestAuth.csrf(client,port))
            .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
            .build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void addsStockAndExposesBatchesSummaryAndHistory() throws Exception {
        UUID id = medicines.create(new MedicineRequest("Stock API Test", "", "100mg", "Tablet", "")).id();
        String json = """
            {"medicineId":"%s","batchNumber":"T1","expiryDate":"2099-12-31","quantity":10,"purchasePrice":2.50,"salePrice":3.00}
            """.formatted(id);
        var created = send("POST", "/api/stock/entries", json);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"quantity\":10", "T1");
        assertThat(send("GET", "/api/stock/batches?medicineId=" + id, null).body()).contains("T1");
        assertThat(send("GET", "/api/stock/summary/" + id, null).body()).contains("\"sellableQuantity\":10");
        assertThat(send("GET", "/api/stock/movements?medicineId=" + id, null).body()).contains("MANUAL_STOCK_IN", "\"balanceAfter\":10");
        assertThat(send("POST", "/api/stock/entries", json.replace("\"quantity\":10", "\"quantity\":0")).statusCode()).isEqualTo(400);
        assertThat(send("POST", "/api/stock/entries", json.replace("\"quantity\":10", "\"quantity\":1.5")).statusCode()).isEqualTo(400);
        assertThat(send("POST", "/api/stock/entries", json.replace("2099-12-31", "2099-12-30")).statusCode()).isEqualTo(409);
        assertThat(send("POST", "/api/stock/entries", json.replace(id.toString(), UUID.randomUUID().toString())).statusCode()).isEqualTo(404);
        assertThat(send("GET", "/api/stock/batches?medicineId=invalid", null).statusCode()).isEqualTo(400);
    }
}


