package pk.mediflow.medicines;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage boundary: replace the memory implementation when PostgreSQL is connected. */
public interface MedicineRepository {
    Medicine save(Medicine medicine);
    Optional<Medicine> findById(UUID id);
    List<Medicine> findAll();
}
