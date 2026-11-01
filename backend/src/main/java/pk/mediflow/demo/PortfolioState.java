package pk.mediflow.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

@Component
@Profile("portfolio-demo")
@SessionScope
public class PortfolioState extends MemoryDemoState { }
