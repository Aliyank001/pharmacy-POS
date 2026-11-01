package pk.mediflow.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "application_state")
public class ApplicationStateEntity {
    @Id private Integer id;
    @Column(nullable = false) private boolean demoSeeded;
    protected ApplicationStateEntity() { }
    public boolean isDemoSeeded() { return demoSeeded; }
    public void markDemoSeeded() { demoSeeded = true; }
}
