package tn.esprit.reservation.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI reservationOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CampusFlow Reservation API")
                .version("1.0.0")
                .description("Manage campus rooms, availability and reservations."));
    }
}
