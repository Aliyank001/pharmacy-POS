package pk.mediflow.demo;

import java.net.URI;
import java.net.http.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles({"portfolio-demo","live"})
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class PublicDemoLimitsTest {
    @LocalServerPort int port;
    final HttpClient client=HttpClient.newHttpClient();
    HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path))
            .header("X-Forwarded-Proto","https").build(),HttpResponse.BodyHandlers.ofString());
    }
    @Test void sessionsAreBoundedAndRateLimitsPreserveHealthChecks() throws Exception {
        var first=get("/api/auth/csrf");
        assertThat(first.statusCode()).isEqualTo(200);
        assertThat(first.headers().firstValue("Set-Cookie").orElseThrow()).contains("Secure","HttpOnly","SameSite=Lax");
        assertThat(first.headers().firstValue("Strict-Transport-Security")).isPresent();
        for(int i=1;i<50;i++) assertThat(get("/api/auth/csrf").statusCode()).isEqualTo(200);
        assertThat(get("/api/auth/csrf").statusCode()).isEqualTo(503);
        HttpResponse<String> limited=null;
        for(int i=0;i<241;i++) {
            limited=get("/api/auth/setup");
            if(limited.statusCode()==429) break;
        }
        assertThat(limited.statusCode()).isEqualTo(429);
        assertThat(limited.headers().firstValue("Retry-After")).contains("60");
        assertThat(get("/api/health").statusCode()).isEqualTo(200);
    }
}
