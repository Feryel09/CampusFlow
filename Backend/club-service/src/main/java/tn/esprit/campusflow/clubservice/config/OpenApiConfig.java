package tn.esprit.campusflow.clubservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI clubServiceOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("CampusFlow - Club Management API")
                .description("API REST de gestion des clubs, des adhésions et des activités.")
                .version("1.0.0"));
    }
}
