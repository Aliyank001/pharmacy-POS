package pk.mediflow.sales;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("!test & !portfolio-demo")
@Transactional(readOnly = true)
public class JpaSaleRepository implements SaleRepository {
    private final EntityManager entities;
    public JpaSaleRepository(EntityManager entities) { this.entities = entities; }
    @Transactional
    public void save(Sale sale, CheckoutRequest request) { entities.persist(new SaleEntity(sale, request)); }
    public Optional<Sale> find(UUID id) { return Optional.ofNullable(entities.find(SaleEntity.class, id)).map(SaleEntity::toDomain); }
    public Optional<CheckoutRequest> request(UUID id) { return Optional.ofNullable(entities.find(SaleEntity.class, id)).map(SaleEntity::toRequest); }
    public List<Sale> findAll() {
        return entities.createQuery("from SaleEntity order by createdAt desc", SaleEntity.class).getResultList().stream().map(SaleEntity::toDomain).toList();
    }
}

