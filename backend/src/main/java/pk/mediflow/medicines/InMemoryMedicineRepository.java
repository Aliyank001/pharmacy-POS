package pk.mediflow.medicines;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@org.springframework.context.annotation.Profile("test")
@Repository
public class InMemoryMedicineRepository implements MedicineRepository {
    private final ConcurrentHashMap<UUID, Medicine> medicines = new ConcurrentHashMap<>();
    public void clear() { medicines.clear(); }

    @Override
    public Medicine save(Medicine medicine) {
        medicines.put(medicine.id(), medicine);
        return medicine;
    }

    @Override
    public Optional<Medicine> findById(UUID id) {
        return Optional.ofNullable(medicines.get(id));
    }

    @Override
    public List<Medicine> findAll() {
        return List.copyOf(medicines.values());
    }
}

