package pk.mediflow.persistence;

import java.util.function.Supplier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Only used by unit/API tests that explicitly select the test profile. */
@Component
@Profile({"test", "portfolio-demo"})
public class MemoryWorkUnit implements WorkUnit {
    private static final Object LOCK = new Object();
    public <T> T write(Supplier<T> action) { synchronized (LOCK) { return action.get(); } }
}

