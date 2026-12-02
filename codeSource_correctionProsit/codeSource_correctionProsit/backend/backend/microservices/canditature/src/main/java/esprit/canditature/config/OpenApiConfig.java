package esprit.canditature.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI candidatureOpenApi(@Value("${server.port:8085}") String port) {
        return new OpenAPI()
                .info(new Info()
                        .title("Candidature Microservice API")
                        .version("1.0.0")
                        .description("REST API managing job applications with synchronous OpenFeign calls to CANDIDAT and JOB"))
                .servers(List.of(new Server().url("http://localhost:" + port).description("Local")));
    }
}
