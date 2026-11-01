package pk.mediflow.medicines;

import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "medicines")
public class MedicineEntity {
    @Id private UUID id;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, length = 150) private String genericName;
    @Column(nullable = false, length = 60) private String strength;
    @Column(nullable = false, length = 60) private String dosageForm;
    @Column(nullable = false, length = 150) private String manufacturer;
    @Column(nullable = false) private boolean active;
    protected MedicineEntity() { }
    MedicineEntity(Medicine medicine) {
        id = medicine.id(); name = medicine.name(); genericName = medicine.genericName();
        strength = medicine.strength(); dosageForm = medicine.dosageForm();
        manufacturer = medicine.manufacturer(); active = medicine.active();
    }
    Medicine toDomain() { return new Medicine(id, name, genericName, strength, dosageForm, manufacturer, active); }
}
