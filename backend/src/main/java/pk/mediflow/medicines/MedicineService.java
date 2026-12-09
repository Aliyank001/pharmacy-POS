package pk.mediflow.medicines;

import pk.mediflow.persistence.WorkUnit;
import pk.mediflow.persistence.MemoryWorkUnit;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MedicineService {
    private final MedicineRepository repository;
    private final WorkUnit work;

    public MedicineService(MedicineRepository repository) {
        this(repository, new MemoryWorkUnit());
    }

    @Autowired
    public MedicineService(MedicineRepository repository, WorkUnit work) {
        this.repository = repository;
        this.work = work;
    }

    public record MedicinePage(List<Medicine> content, int page, int size, long totalElements, int totalPages) { }

    public MedicinePage list(String search, Boolean active, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be >= 0 and size between 1 and 100");
        }
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<Medicine> matches = repository.findAll().stream()
            .filter(m -> active == null || m.active() == active)
            .filter(m -> (m.name() + " " + m.genericName()).toLowerCase(Locale.ROOT).contains(query))
            .sorted(Comparator.comparing(Medicine::name, String.CASE_INSENSITIVE_ORDER).thenComparing(Medicine::id))
            .toList();
        int from = (int) Math.min((long) page * size, matches.size());
        int to = Math.min(from + size, matches.size());
        return new MedicinePage(matches.subList(from, to), page, size, matches.size(), (matches.size() + size - 1) / size);
    }

    public Medicine get(UUID id) {
        return repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
    }

    public Medicine create(MedicineRequest request) {
        return work.write(() -> repository.save(fromRequest(UUID.randomUUID(), request, true)));
    }

    public Medicine update(UUID id, MedicineRequest request) {
        return work.write(() -> updateInternal(id, request));
    }

    private Medicine updateInternal(UUID id, MedicineRequest request) {
        Medicine existing = get(id);
        return repository.save(fromRequest(id, request, existing.active()));
    }

    public Medicine deactivate(UUID id) {
        return work.write(() -> deactivateInternal(id));
    }

    public Medicine activate(UUID id) {
        return work.write(() -> {
            Medicine m=get(id);
            return repository.save(new Medicine(m.id(),m.name(),m.genericName(),m.strength(),m.dosageForm(),m.manufacturer(),true));
        });
    }

    private Medicine deactivateInternal(UUID id) {
        Medicine m = get(id);
        return repository.save(new Medicine(m.id(), m.name(), m.genericName(), m.strength(),
            m.dosageForm(), m.manufacturer(), false));
    }

    private Medicine fromRequest(UUID id, MedicineRequest request, boolean active) {
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Medicine details are required");
        return new Medicine(id, field(request.name(), "name", true, 150),
            field(request.genericName(), "genericName", false, 150),
            field(request.strength(), "strength", true, 60),
            field(request.dosageForm(), "dosageForm", true, 60),
            field(request.manufacturer(), "manufacturer", false, 150), active);
    }

    private String field(String value, String name, boolean required, int maxLength) {
        String cleaned = value == null ? "" : value.trim();
        if ((required && cleaned.isEmpty()) || cleaned.length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                name + (required ? " is required and" : "") + " must be at most " + maxLength + " characters");
        }
        return cleaned;
    }
}

