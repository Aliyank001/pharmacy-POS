package pk.mediflow.medicines;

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
public class JpaMedicineRepository implements MedicineRepository {
    private final EntityManager entities;
    public JpaMedicineRepository(EntityManager entities) { this.entities = entities; }
    @Transactional
    public Medicine save(Medicine medicine) { entities.merge(new MedicineEntity(medicine)); return medicine; }
    public Optional<Medicine> findById(UUID id) {
        return Optional.ofNullable(entities.find(MedicineEntity.class, id)).map(MedicineEntity::toDomain);
    }
    public List<Medicine> findAll() {
        return entities.createQuery("from MedicineEntity", MedicineEntity.class).getResultList().stream().map(MedicineEntity::toDomain).toList();
    }
}

