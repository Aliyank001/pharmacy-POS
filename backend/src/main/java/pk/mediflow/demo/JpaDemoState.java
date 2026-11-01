package pk.mediflow.demo;

import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import pk.mediflow.persistence.ApplicationStateEntity;

@Repository
@Profile("!test & !portfolio-demo")
@Transactional(readOnly = true)
public class JpaDemoState implements DemoState {
    private final EntityManager entities;
    public JpaDemoState(EntityManager entities) { this.entities = entities; }
    public boolean loaded() { return entities.find(ApplicationStateEntity.class, 1).isDemoSeeded(); }
    @Transactional
    public void markLoaded() { entities.find(ApplicationStateEntity.class, 1).markDemoSeeded(); }
}

