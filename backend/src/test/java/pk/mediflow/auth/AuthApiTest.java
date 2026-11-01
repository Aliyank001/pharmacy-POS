package pk.mediflow.auth;

import java.net.*;
import java.net.http.*;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import pk.mediflow.support.TestAuth;
import static org.assertj.core.api.Assertions.*;

@DirtiesContext
@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthApiTest {
    @LocalServerPort int port;
    private final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).connectTimeout(Duration.ofSeconds(5)).build();
    private HttpResponse<String> send(String method,String path,String body,boolean csrf) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).timeout(Duration.ofSeconds(10)).header("Content-Type","application/json");
        if(csrf)request.header("X-CSRF-TOKEN",TestAuth.csrf(client,port));
        return client.send(request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    @Test
    void signupSessionLoginLogoutAndCsrfAreEnforced() throws Exception {
        assertThat(send("GET","/api/auth/me",null,false).statusCode()).isEqualTo(401);
        assertThat(send("GET","/api/medicines",null,false).statusCode()).isEqualTo(401);
        String signup="{\"name\":\"Test Admin\",\"email\":\"admin@example.test\",\"cnic\":\"12345-1234567-1\",\"password\":\"Testing123!\",\"confirmPassword\":\"Testing123!\"}";
        assertThat(send("POST","/api/auth/signup",signup,false).statusCode()).isEqualTo(403);
        assertThat(send("POST","/api/auth/signup",signup.replace("12345-1234567-1","invalid"),true).statusCode()).isEqualTo(400);
        var registered=send("POST","/api/auth/signup",signup,true);
        assertThat(registered.statusCode()).isEqualTo(201);
        assertThat(registered.body()).contains("maskedCnic","ADMIN").doesNotContain("12345-1234567-1","Testing123!","passwordHash","cnicHash");
        assertThat(registered.headers().allValues("Set-Cookie").toString()).contains("HttpOnly","SameSite=Lax");
        assertThat(send("GET","/api/auth/me",null,false).statusCode()).isEqualTo(200);
        assertThat(send("GET","/api/medicines",null,false).statusCode()).isEqualTo(200);
        assertThat(send("POST","/api/medicines","{}",false).statusCode()).isEqualTo(403);
        assertThat(send("POST","/api/auth/signup",signup,true).statusCode()).isEqualTo(409);
        assertThat(send("POST","/api/auth/logout",null,true).statusCode()).isEqualTo(204);
        assertThat(send("GET","/api/auth/me",null,false).statusCode()).isEqualTo(401);
        assertThat(send("GET","/api/sales",null,false).statusCode()).isEqualTo(401);
        String login="{\"email\":\"ADMIN@example.test\",\"password\":\"Testing123!\"}";
        assertThat(send("POST","/api/auth/login",login.replace("Testing123!","Wrong123!"),true).statusCode()).isEqualTo(401);
        assertThat(send("POST","/api/auth/login",login,true).statusCode()).isEqualTo(200);
        assertThat(send("GET","/api/stock/batches",null,false).statusCode()).isEqualTo(200);
    }
}

