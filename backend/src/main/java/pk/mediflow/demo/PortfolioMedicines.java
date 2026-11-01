package pk.mediflow.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.web.context.annotation.SessionScope;
import pk.mediflow.medicines.InMemoryMedicineRepository;

@Repository
@Profile("portfolio-demo")
@SessionScope
public class PortfolioMedicines extends InMemoryMedicineRepository { }
