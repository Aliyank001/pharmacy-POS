package pk.mediflow.demo;

import java.net.*;
import java.net.http.*;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import pk.mediflow.support.TestAuth;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("portfolio-demo")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class PortfolioDemoApiTest {
    @LocalServerPort int port;
    @Autowired ApplicationContext context;
    HttpClient visitor() { return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).connectTimeout(Duration.ofSeconds(5)).build(); }
    HttpResponse<String> send(HttpClient client,String method,String path,String body) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).timeout(Duration.ofSeconds(15)).header("Content-Type","application/json");
        if(!method.equals("GET"))request.header("X-CSRF-TOKEN",TestAuth.csrf(client,port));
        return client.send(request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    void login(HttpClient client) throws Exception {
        assertThat(send(client,"POST","/api/auth/login","{\"email\":\"demo@mediflow.local\",\"password\":\"Demo123!\"}").statusCode()).isEqualTo(200);
        assertThat(send(client,"POST","/api/demo/reset",null).statusCode()).isEqualTo(200);
    }
    @Test
    void databaseIsAbsentSignupIsClosedAndVisitorChangesAreIsolatedAndResettable() throws Exception {
        assertThat(context.getBeansOfType(javax.sql.DataSource.class)).isEmpty();
        assertThat(context.getBeansOfType(jakarta.persistence.EntityManagerFactory.class)).isEmpty();
        HttpClient first=visitor(),second=visitor();
        assertThat(send(first,"GET","/api/auth/setup",null).body()).contains("\"portfolioDemo\":true","\"setupRequired\":false");
        assertThat(send(first,"POST","/api/auth/signup","{}").statusCode()).isEqualTo(403);
        assertThat(send(first,"GET","/api/medicines",null).statusCode()).isEqualTo(401);
        login(first);login(second);
        assertThat(send(first,"GET","/api/demo/pos/returns",null).body()).isEqualTo("[]");
        assertThat(send(first,"POST","/api/demo/pos/adjustments","{}").statusCode()).isEqualTo(400);
        String reportPath="/api/demo/pos/report?from="+java.time.LocalDate.now(java.time.ZoneId.of("Asia/Karachi")).minusDays(7)+"&to="+java.time.LocalDate.now(java.time.ZoneId.of("Asia/Karachi"));
        assertThat(send(first,"GET",reportPath,null).body()).contains("\"bills\":5","\"netSales\":");
        assertThat(send(first,"GET",reportPath.replace("/report?","/report.csv?"),null).body()).contains("Date,Gross sales PKR","TOTAL,");
        assertThat(send(first,"GET","/api/medicines",null).body()).contains("\"totalElements\":8");
        var created=send(first,"POST","/api/medicines","{\"name\":\"Visitor Only\",\"strength\":\"100mg\",\"dosageForm\":\"Tablet\"}");
        assertThat(created.statusCode()).isEqualTo(201);
        String location=created.headers().firstValue("Location").orElseThrow();
        assertThat(send(first,"GET",location,null).statusCode()).isEqualTo(200);
        assertThat(send(second,"GET",location,null).statusCode()).isEqualTo(404);
        assertThat(send(first,"GET","/api/medicines",null).body()).contains("\"totalElements\":9");
        assertThat(send(second,"GET","/api/medicines",null).body()).contains("\"totalElements\":8");
        String medicineId=location.substring(location.lastIndexOf('/')+1);
        String entry="{\"medicineId\":\""+medicineId+"\",\"batchNumber\":\"VISITOR-ONLY\",\"expiryDate\":\"2099-12-31\",\"quantity\":5,\"purchasePrice\":1,\"salePrice\":2}";
        assertThat(send(first,"POST","/api/stock/entries",entry).statusCode()).isEqualTo(201);
        String checkout="{\"checkoutId\":\""+java.util.UUID.randomUUID()+"\",\"items\":[{\"medicineId\":\""+medicineId+"\",\"quantity\":2}],\"cashReceived\":10}";
        assertThat(send(first,"POST","/api/sales/checkout",checkout).statusCode()).isEqualTo(201);
        assertThat(send(first,"GET","/api/sales",null).body()).contains("Visitor Only");
        assertThat(send(second,"GET","/api/sales",null).body()).contains("Panadol", "Vitamin C").doesNotContain("Visitor Only");
        assertThat(send(second,"GET","/api/stock/batches",null).body()).doesNotContain("VISITOR-ONLY");
        assertThat(send(first,"POST","/api/demo/reset",null).statusCode()).isEqualTo(200);
        assertThat(send(first,"GET","/api/medicines",null).body()).contains("\"totalElements\":8").doesNotContain("Visitor Only");
        assertThat(send(first,"GET","/api/sales",null).body()).contains("Panadol", "Vitamin C").doesNotContain("Visitor Only");
        assertThat(send(second,"GET","/api/stock/batches",null).body()).contains("DEMO-1");
        assertThat(send(first,"POST","/api/auth/logout",null).statusCode()).isEqualTo(204);
        assertThat(send(first,"GET","/api/stock/batches",null).statusCode()).isEqualTo(401);
        assertThat(send(second,"GET","/api/medicines",null).statusCode()).isEqualTo(200);
    }
}
