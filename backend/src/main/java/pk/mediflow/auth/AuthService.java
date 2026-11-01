package pk.mediflow.auth;

import pk.mediflow.persistence.WorkUnit;
import pk.mediflow.persistence.MemoryWorkUnit;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@org.springframework.context.annotation.Profile("!portfolio-demo")
@Service
public class AuthService {
    private final AdminRepository repository;
    private final PasswordEncoder encoder;
    private final String dummyHash;
    private final WorkUnit work;

    public AuthService(AdminRepository repository, PasswordEncoder encoder) {
        this(repository, encoder, new MemoryWorkUnit());
    }

    @Autowired
    public AuthService(AdminRepository repository, PasswordEncoder encoder, WorkUnit work) {
        this.repository = repository; this.encoder = encoder;
        this.work = work;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public boolean setupRequired() { return !repository.exists(); }

    public AdminView signup(SignupRequest request) {
        return work.write(() -> signupInternal(request));
    }

    private AdminView signupInternal(SignupRequest request) {
        if (repository.exists()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Admin account already exists. Please log in.");
        if (request == null) throw bad("Signup details are required");
        String name = request.name() == null ? "" : request.name().trim();
        if (name.length() < 2 || name.length() > 100 || !name.matches("[\\p{L}][\\p{L}\\p{M} .'-]*")) {
            throw bad("Name must be 2-100 characters and contain letters, spaces, apostrophes or hyphens");
        }
        String email = email(request.email());
        String input = request.cnic() == null ? "" : request.cnic().trim();
        if (!input.matches("(?:[1-9][0-9]{12}|[1-9][0-9]{4}-[0-9]{7}-[0-9])")) {
            throw bad("CNIC must contain 13 digits, e.g. 12345-1234567-1");
        }
        String cnic = input.replace("-", "");
        if (cnic.chars().distinct().count() == 1) throw bad("CNIC cannot contain the same digit repeated");
        String password = request.password();
        if (password == null || password.length() < 8 || password.length() > 64
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !password.matches("(?s).*[a-z].*") || !password.matches("(?s).*[A-Z].*")
                || !password.matches("(?s).*[0-9].*") || !password.matches("(?s).*[^a-zA-Z0-9\\s].*")
                || password.chars().anyMatch(Character::isWhitespace)) {
            throw bad("Password must be 8-64 characters with uppercase, lowercase, a number and a symbol, without spaces (maximum 72 UTF-8 bytes)");
        }
        if (!password.equals(request.confirmPassword())) throw bad("Passwords do not match");
        AdminAccount account = new AdminAccount(UUID.randomUUID(), name, email, hash(cnic),
            "*****-***" + cnic.substring(8, 12) + "-*", encoder.encode(password));
        if (!repository.createFirst(account)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Admin account already exists. Please log in.");
        return view(account);
    }

    public AdminView login(LoginRequest request) {
        if (request == null || request.email() == null || request.password() == null
                || request.email().length() > 254 || request.password().getBytes(StandardCharsets.UTF_8).length > 72) throw invalidLogin();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        var account = repository.findByEmail(email);
        boolean matches = encoder.matches(request.password(), account.map(AdminAccount::passwordHash).orElse(dummyHash));
        if (!matches || account.isEmpty()) throw invalidLogin();
        return view(account.get());
    }

    public AdminView current(String email) {
        return repository.findByEmail(email).map(this::view).orElseThrow(this::invalidLogin);
    }

    private String email(String input) {
        String result = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        if (result.length() > 254 || !result.matches("[a-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[a-z0-9!#$%&'*+/=?^_`{|}~-]+)*@[a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]*[a-z0-9])?)+")) {
            throw bad("Provide a valid email address");
        }
        return result;
    }

    private String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
    private AdminView view(AdminAccount account) { return new AdminView(account.id(), account.name(), account.email(), account.maskedCnic(), "ADMIN"); }
    private ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private ResponseStatusException invalidLogin() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"); }
}


