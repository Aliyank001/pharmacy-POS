package pk.mediflow.medicines;

import java.util.UUID;

public record Medicine(UUID id, String name, String genericName, String strength,
                       String dosageForm, String manufacturer, boolean active) { }
