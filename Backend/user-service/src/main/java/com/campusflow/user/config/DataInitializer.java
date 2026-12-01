package com.campusflow.user.config;

import com.campusflow.user.service.BootstrapService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Lance la création des données de départ à chaque démarrage de l'application. */
@Component
public class DataInitializer implements ApplicationRunner {

    private final BootstrapService bootstrapService;

    public DataInitializer(BootstrapService bootstrapService) {
        this.bootstrapService = bootstrapService;
    }

    @Override
    public void run(ApplicationArguments args) {
        bootstrapService.seed();
    }
}
