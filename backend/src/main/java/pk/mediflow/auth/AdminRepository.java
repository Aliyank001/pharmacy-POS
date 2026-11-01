package pk.mediflow.auth;

import java.util.Optional;

public interface AdminRepository {
    boolean exists();
    Optional<AdminAccount> findByEmail(String email);
    boolean createFirst(AdminAccount account);
}
