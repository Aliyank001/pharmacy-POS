package pk.mediflow.inventory;

import java.util.List;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("!test & !portfolio-demo")
@Transactional(readOnly = true)
public class JpaStockRepository implements StockRepository {
    private final EntityManager entities;
    public JpaStockRepository(EntityManager entities) { this.entities = entities; }
    public List<StockBatch> batches() {
        return entities.createQuery("from StockBatchEntity", StockBatchEntity.class).getResultList().stream().map(StockBatchEntity::toDomain).toList();
    }
    public List<StockMovement> movements() {
        return entities.createQuery("from StockMovementEntity", StockMovementEntity.class).getResultList().stream().map(StockMovementEntity::toDomain).toList();
    }
    @Transactional
    public void record(StockBatch batch, StockMovement movement) {
        entities.merge(new StockBatchEntity(batch));
        entities.persist(new StockMovementEntity(movement));
    }
}

