package pk.mediflow.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.web.context.annotation.SessionScope;
import pk.mediflow.sales.InMemorySaleRepository;

@Repository
@Profile("portfolio-demo")
@SessionScope
public class PortfolioSales extends InMemorySaleRepository { }
