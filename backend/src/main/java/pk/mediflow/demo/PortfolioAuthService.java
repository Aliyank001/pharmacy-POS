package pk.mediflow.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pk.mediflow.auth.*;

/** Public synthetic credentials for the disposable portfolio sandbox, not a real admin. */
@Service
@Profile("portfolio-demo")
public class PortfolioAuthService extends AuthService {
    public PortfolioAuthService(PasswordEncoder encoder) {
        super(new InMemoryAdminRepository(), encoder);
        super.signup(new SignupRequest("Demo Visitor", "demo@mediflow.local", "12345-1234567-1", "Demo123!", "Demo123!"));
    }
    @Override
    public AdminView signup(SignupRequest request) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Signup is disabled. Use the public demo login.");
    }
}
