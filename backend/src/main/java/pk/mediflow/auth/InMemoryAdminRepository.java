package pk.mediflow.auth;

import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("test")
public class InMemoryAdminRepository implements AdminRepository {
    private AdminAccount admin;
    public synchronized boolean exists() { return admin != null; }
    public synchronized Optional<AdminAccount> findByEmail(String email) {
        return admin != null && admin.email().equals(email) ? Optional.of(admin) : Optional.empty();
    }
    public synchronized boolean createFirst(AdminAccount account) {
        if (admin != null) return false;
        admin = account;
        return true;
    }
}
