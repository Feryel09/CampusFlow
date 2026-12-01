package com.campusflow.event.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI eventOpenApi(@Value("${server.port:8082}") String port) {
        return new OpenAPI()
                .info(new Info()
                        .title("Event Microservice API")
                        .version("1.0.0")
                        .description("REST API of CampusFlow to manage events, their categories and "
                                + "the registrations of students (one category has many events, "
                                + "one event has many registrations).")
                        .contact(new Contact().name("TechFlow - CampusFlow")))
                .servers(List.of(new Server().url("http://localhost:" + port).description("Local")));
    }
}
