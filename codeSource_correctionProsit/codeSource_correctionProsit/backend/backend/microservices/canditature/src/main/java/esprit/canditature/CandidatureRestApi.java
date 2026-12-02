package esprit.canditature;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping({"/candidature", "/mic3/candidature"})
public class CandidatureRestApi {

    @Value("${server.port:8085}")
    private String instancePort;

    @GetMapping ("/hello")
    public String sayHello() {

        return "Hello Im microservice 3!";
    }

    @GetMapping("/instance")
    public String instance() {
        return "CANDITATURE instance on port " + instancePort;
    }
}
