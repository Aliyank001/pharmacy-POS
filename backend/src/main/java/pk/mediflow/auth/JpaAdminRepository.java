package pk.mediflow.auth;

import java.util.Optional;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("!test & !portfolio-demo")
@Transactional(readOnly = true)
public class JpaAdminRepository implements AdminRepository {
    private final EntityManager entities;
    public JpaAdminRepository(EntityManager entities) { this.entities = entities; }
    public boolean exists() { return entities.createQuery("select count(a) from AdminEntity a", Long.class).getSingleResult() > 0; }
    public Optional<AdminAccount> findByEmail(String email) {
        return entities.createQuery("from AdminEntity a where a.email = :email", AdminEntity.class)
            .setParameter("email", email).getResultList().stream().findFirst().map(AdminEntity::toDomain);
    }
    @Transactional
    public boolean createFirst(AdminAccount account) {
        if (exists()) return false;
        entities.persist(new AdminEntity(account));
        return true;
    }
}

