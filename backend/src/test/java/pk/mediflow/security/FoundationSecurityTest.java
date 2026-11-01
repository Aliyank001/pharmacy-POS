package pk.mediflow.security;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.assertThat;
@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FoundationSecurityTest {
    @LocalServerPort int port;
    @Test void healthIsPublicAndOtherEndpointsAreProtected() throws Exception {
        var client = HttpClient.newHttpClient();
        var health = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/health")).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(health.statusCode()).isEqualTo(200);
        assertThat(health.body()).contains("MediFlow PK", "UP");
        var protectedResponse = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/users")).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(protectedResponse.statusCode()).isEqualTo(401);
        var medicines = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/medicines")).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(medicines.statusCode()).isEqualTo(401);
        var stock = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/stock/batches")).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(stock.statusCode()).isEqualTo(401);
        var sales = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/sales")).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(sales.statusCode()).isEqualTo(401);
    }
}


