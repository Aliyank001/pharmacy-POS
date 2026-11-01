package pk.mediflow.auth;

import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Cookie;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;
    private final HttpSessionSecurityContextRepository contexts;
    private final HttpSessionCsrfTokenRepository csrf;
    private final org.springframework.core.env.Environment environment;

    public AuthController(AuthService service, HttpSessionSecurityContextRepository contexts, HttpSessionCsrfTokenRepository csrf, org.springframework.core.env.Environment environment) {
        this.service = service; this.contexts = contexts; this.csrf = csrf;
        this.environment = environment;
    }
    @GetMapping("/setup")
    public Map<String, Boolean> setup() { return Map.of("setupRequired", service.setupRequired(), "portfolioDemo", environment.acceptsProfiles(org.springframework.core.env.Profiles.of("portfolio-demo"))); }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) { return Map.of("token", token.getToken(), "headerName", token.getHeaderName()); }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminView signup(@RequestBody SignupRequest body, HttpServletRequest request, HttpServletResponse response) {
        AdminView admin = service.signup(body);
        startSession(admin, request, response);
        return admin;
    }

    @PostMapping("/login")
    public AdminView login(@RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        AdminView admin = service.login(body);
        startSession(admin, request, response);
        return admin;
    }

    @GetMapping("/me")
    public AdminView me(Authentication authentication) { return service.current(authentication.getName()); }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        csrf.saveToken(null, request, response);
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        Cookie cookie = new Cookie("JSESSIONID", "");
        cookie.setPath("/"); cookie.setHttpOnly(true); cookie.setSecure(request.isSecure()); cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", "Lax"); response.addCookie(cookie);
    }

    private void startSession(AdminView admin, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(true);
        request.changeSessionId();
        var authentication = UsernamePasswordAuthenticationToken.authenticated(admin.email(), null,
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        csrf.saveToken(null, request, response);
    }
}
