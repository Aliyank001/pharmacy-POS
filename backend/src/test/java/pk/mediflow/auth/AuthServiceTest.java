package pk.mediflow.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.assertj.core.api.Assertions.*;

class AuthServiceTest {
    private final AdminRepository repository = new InMemoryAdminRepository();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AuthService service = new AuthService(repository,encoder);
    private SignupRequest request(String email,String cnic,String password,String confirmation) {
        return new SignupRequest("Test Admin",email,cnic,password,confirmation);
    }
    @Test
    void normalizesSignupHashesCredentialsAndClosesSetup() {
        var view=service.signup(request("  ADMIN@Example.Test  ","12345-1234567-1","Testing123!","Testing123!"));
        assertThat(view.email()).isEqualTo("admin@example.test");
        assertThat(view.maskedCnic()).doesNotContain("12345");
        var account=repository.findByEmail(view.email()).orElseThrow();
        assertThat(account.passwordHash()).isNotEqualTo("Testing123!");
        assertThat(encoder.matches("Testing123!",account.passwordHash())).isTrue();
        assertThat(account.cnicHash()).hasSize(64).doesNotContain("12345-1234567-1");
        assertThat(service.setupRequired()).isFalse();
        assertThat(service.login(new LoginRequest("ADMIN@EXAMPLE.TEST","Testing123!"))).isEqualTo(view);
        assertThatThrownBy(()->service.signup(request("second@example.test","54321-1234567-1","Testing123!","Testing123!"))).hasMessageContaining("409");
    }
    @Test
    void rejectsInvalidCnicWithoutCreatingAccount() {
        for(String cnic:new String[]{"","123","12345-123456-1","0000000000000","1111111111111","12345x1234567x1","12345-1234567-12"}) {
            assertThatThrownBy(()->service.signup(request("admin@example.test",cnic,"Testing123!","Testing123!"))).hasMessageContaining("CNIC");
        }
        assertThat(service.setupRequired()).isTrue();
        assertThat(service.signup(request("admin@example.test","1234512345671","Testing123!","Testing123!"))).isNotNull();
    }
    @Test
    void rejectsInvalidEmailWeakPasswordsAndMismatch() {
        assertThatThrownBy(()->service.signup(request("bad-email","1234512345671","Testing123!","Testing123!"))).hasMessageContaining("email");
        for(String password:new String[]{"short","testing123!","TESTING123!","Testingonly!","Testing1234","Testing 123!"}) {
            assertThatThrownBy(()->service.signup(request("admin@example.test","1234512345671",password,password))).hasMessageContaining("Password");
        }
        assertThatThrownBy(()->service.signup(request("admin@example.test","1234512345671","Testing123!","Different123!"))).hasMessageContaining("do not match");
        assertThat(service.setupRequired()).isTrue();
    }
    @Test
    void loginUsesGenericFailureMessage() {
        service.signup(request("admin@example.test","1234512345671","Testing123!","Testing123!"));
        assertThatThrownBy(()->service.login(new LoginRequest("admin@example.test","Wrong123!"))).hasMessageContaining("Invalid email or password");
        assertThatThrownBy(()->service.login(new LoginRequest("missing@example.test","Wrong123!"))).hasMessageContaining("Invalid email or password");
    }
}

