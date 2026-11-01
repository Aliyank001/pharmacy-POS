package pk.mediflow.support;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.regex.Pattern;

/** Real session-cookie and CSRF flow for API integration tests; security is never bypassed. */
public final class TestAuth {
    private TestAuth() { }
    public static HttpClient login(int port) throws Exception {
        HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
            .connectTimeout(Duration.ofSeconds(5)).build();
        var setup = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/auth/setup")).build(), HttpResponse.BodyHandlers.ofString());
        boolean first = setup.body().contains("\"setupRequired\":true");
        String body = first
            ? "{\"name\":\"Test Admin\",\"email\":\"api-admin@example.test\",\"cnic\":\"12345-1234567-1\",\"password\":\"Testing123!\",\"confirmPassword\":\"Testing123!\"}"
            : "{\"email\":\"api-admin@example.test\",\"password\":\"Testing123!\"}";
        var response = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/auth/"+(first?"signup":"login")))
            .header("Content-Type","application/json").header("X-CSRF-TOKEN", csrf(client,port))
            .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200 && response.statusCode() != 201) throw new IllegalStateException("Test login failed: "+response.statusCode());
        return client;
    }
    public static String csrf(HttpClient client, int port) throws Exception {
        var response=client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/auth/csrf")).build(),HttpResponse.BodyHandlers.ofString());
        var matcher=Pattern.compile("\"token\":\"([^\"]+)\"").matcher(response.body());
        if(!matcher.find())throw new IllegalStateException("Missing CSRF token");
        return matcher.group(1);
    }
}
