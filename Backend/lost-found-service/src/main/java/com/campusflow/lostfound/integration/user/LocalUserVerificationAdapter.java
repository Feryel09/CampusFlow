package com.campusflow.lostfound.integration.user;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class LocalUserVerificationAdapter implements UserVerificationPort {

    @Override
    public void verifyUserExists(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Identifiant utilisateur invalide");
        }
    }
}
