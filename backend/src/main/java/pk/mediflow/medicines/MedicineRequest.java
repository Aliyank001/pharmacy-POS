package pk.mediflow.medicines;

public record MedicineRequest(String name, String genericName, String strength,
                              String dosageForm, String manufacturer) { }
