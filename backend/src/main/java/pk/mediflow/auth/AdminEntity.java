package pk.mediflow.auth;

import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "admin_accounts")
public class AdminEntity {
    @Id private UUID id;
    @Column(nullable = false, unique = true) private int singletonSlot;
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, length = 254) private String email;
    @Column(nullable = false, length = 64) private String cnicHash;
    @Column(nullable = false, length = 15) private String maskedCnic;
    @Column(nullable = false, length = 100) private String passwordHash;
    protected AdminEntity() { }
    AdminEntity(AdminAccount account) {
        id = account.id(); singletonSlot = 1; name = account.name(); email = account.email();
        cnicHash = account.cnicHash(); maskedCnic = account.maskedCnic(); passwordHash = account.passwordHash();
    }
    AdminAccount toDomain() { return new AdminAccount(id, name, email, cnicHash, maskedCnic, passwordHash); }
}
