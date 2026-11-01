package pk.mediflow.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.web.context.annotation.SessionScope;
import pk.mediflow.inventory.InMemoryStockRepository;

@Repository
@Profile("portfolio-demo")
@SessionScope
public class PortfolioStock extends InMemoryStockRepository { }
