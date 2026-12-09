package pk.mediflow.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {
    @GetMapping({"/", "/login", "/signup", "/pos", "/medicines", "/stock", "/sales", "/about", "/reports"})
    public String index() { return "forward:/index.html"; }
}
