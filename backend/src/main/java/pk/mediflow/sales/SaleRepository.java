package pk.mediflow.sales;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SaleRepository {
    void save(Sale sale, CheckoutRequest request);
    Optional<Sale> find(UUID id);
    Optional<CheckoutRequest> request(UUID id);
    List<Sale> findAll();
}
