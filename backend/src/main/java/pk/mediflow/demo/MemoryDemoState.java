package pk.mediflow.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
public class MemoryDemoState implements DemoState {
    private boolean loaded;
    public boolean loaded() { return loaded; }
    public void markLoaded() { loaded = true; }
}
