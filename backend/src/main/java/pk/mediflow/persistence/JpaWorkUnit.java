package pk.mediflow.persistence;

import java.util.function.Supplier;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Profile("!test & !portfolio-demo")
public class JpaWorkUnit implements WorkUnit {
    private final TransactionTemplate transaction;
    private final EntityManager entities;
    public JpaWorkUnit(PlatformTransactionManager manager, EntityManager entities) {
        this.transaction = new TransactionTemplate(manager);
        this.entities = entities;
    }
    public <T> T write(Supplier<T> action) {
        return transaction.execute(status -> {
            // A database lock serializes this single pharmacy's mutations across application instances.
            // Nested calls join the same transaction and reuse the lock.
            if (entities.find(ApplicationStateEntity.class, 1, LockModeType.PESSIMISTIC_WRITE) == null) {
                throw new IllegalStateException("Database migration state row is missing");
            }
            return action.get();
        });
    }
}

