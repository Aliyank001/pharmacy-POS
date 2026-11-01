package pk.mediflow.sales;

import java.util.*;
import org.springframework.stereotype.Repository;

@org.springframework.context.annotation.Profile("test")
@Repository
public class InMemorySaleRepository implements SaleRepository {
    private final Map<UUID, Sale> sales = new HashMap<>();
    private final Map<UUID, CheckoutRequest> requests = new HashMap<>();
    public synchronized void clear() { sales.clear(); requests.clear(); }

    public synchronized void save(Sale sale, CheckoutRequest request) {
        requests.put(sale.id(), request);
        sales.put(sale.id(), sale);
    }
    public synchronized Optional<Sale> find(UUID id) { return Optional.ofNullable(sales.get(id)); }
    public synchronized Optional<CheckoutRequest> request(UUID id) { return Optional.ofNullable(requests.get(id)); }
    public synchronized List<Sale> findAll() { return List.copyOf(sales.values()); }
}

