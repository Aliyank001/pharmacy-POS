package pk.mediflow.inventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@org.springframework.context.annotation.Profile("test")
@Repository
public class InMemoryStockRepository implements StockRepository {
    private final Map<UUID, StockBatch> batches = new HashMap<>();
    private final List<StockMovement> movements = new ArrayList<>();
    public synchronized void clear() { batches.clear(); movements.clear(); }

    @Override
    public synchronized List<StockBatch> batches() { return List.copyOf(batches.values()); }

    @Override
    public synchronized List<StockMovement> movements() { return List.copyOf(movements); }

    @Override
    public synchronized void record(StockBatch batch, StockMovement movement) {
        batches.put(batch.id(), batch);
        movements.add(movement);
    }
}

