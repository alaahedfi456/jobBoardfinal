package esprit.canditature.feignClient;

import esprit.canditature.dto.Candidate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** OpenFeign client resolving the CANDIDAT microservice via Eureka. */
@FeignClient(name = "CANDIDAT")
public interface CandidatClient {

    @GetMapping("/candidates/{id}")
    Candidate findById(@PathVariable("id") Long id);
}
