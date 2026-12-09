package pk.mediflow.medicines;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MedicineApiTest {
    @LocalServerPort int port;
    private HttpClient client;

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        if(client==null)client=pk.mediflow.support.TestAuth.login(port);
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json").header("X-CSRF-TOKEN",pk.mediflow.support.TestAuth.csrf(client,port));
        return client.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void medicineLifecycleSearchAndValidation() throws Exception {
        var created = request("POST", "/api/medicines", """
            {"name":"  Panadol  ","genericName":"Paracetamol","strength":"500mg","dosageForm":"Tablet"}
            """);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"name\":\"Panadol\"", "\"active\":true");
        String location = created.headers().firstValue("Location").orElseThrow();
        assertThat(request("GET", location, null).statusCode()).isEqualTo(200);
        var search = request("GET", "/api/medicines?search=PARACETAMOL&active=true&size=1", null);
        assertThat(search.statusCode()).isEqualTo(200);
        assertThat(search.body()).contains("Panadol", "\"totalElements\":1");

        var updated = request("PUT", location, """
            {"name":"Panadol Extra","genericName":"Paracetamol","strength":"500mg","dosageForm":"Tablet","manufacturer":"Demo"}
            """);
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(updated.body()).contains("Panadol Extra");
        assertThat(request("PATCH", location + "/deactivate", null).body()).contains("\"active\":false");
        assertThat(request("GET", "/api/medicines?search=Panadol&active=true", null).body())
            .contains("\"totalElements\":0");
        assertThat(request("GET", "/api/medicines?search=Panadol&active=false", null).body())
            .contains("Panadol Extra");
        assertThat(request("PATCH", location + "/activate", null).body()).contains("\"active\":true");
        assertThat(request("GET", "/api/medicines?search=Panadol&active=true", null).body())
            .contains("\"totalElements\":1");
        assertThat(request("POST", "/api/medicines", "{\"name\":\" \"}").statusCode()).isEqualTo(400);
        assertThat(request("POST", "/api/medicines", "{").statusCode()).isEqualTo(400);
        assertThat(request("GET", "/api/medicines?page=-1", null).statusCode()).isEqualTo(400);
        assertThat(request("GET", "/api/medicines?size=101", null).statusCode()).isEqualTo(400);
        assertThat(request("GET", "/api/medicines/invalid-id", null).statusCode()).isEqualTo(400);
        assertThat(request("GET", "/api/medicines/" + UUID.randomUUID(), null).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/api/users", null).statusCode()).isEqualTo(403);
    }
}



