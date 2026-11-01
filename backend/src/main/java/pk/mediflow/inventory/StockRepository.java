package pk.mediflow.inventory;

import java.util.List;

public interface StockRepository {
    List<StockBatch> batches();
    List<StockMovement> movements();
    /** Save a batch balance and its movement together. */
    void record(StockBatch batch, StockMovement movement);
}
