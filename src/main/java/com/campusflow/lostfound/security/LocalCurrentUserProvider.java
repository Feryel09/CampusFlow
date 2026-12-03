package com.campusflow.lostfound.security;

import com.campusflow.lostfound.exception.AuthenticationRequiredException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Profile("local")
public class LocalCurrentUserProvider implements CurrentUserProvider {

    private final HttpServletRequest request;

    public LocalCurrentUserProvider(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public CurrentUser getCurrentUser() {
        String userIdHeader = request.getHeader("X-User-Id");
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw new AuthenticationRequiredException("Authentification requise");
        }
        try {
            long userId = Long.parseLong(userIdHeader);
            if (userId <= 0) {
                throw new NumberFormatException();
            }
            return new CurrentUser(userId, readRoles());
        } catch (NumberFormatException exception) {
            throw new AuthenticationRequiredException("Identifiant utilisateur local invalide");
        }
    }

    private Set<String> readRoles() {
        String rolesHeader = request.getHeader("X-User-Roles");
        if (rolesHeader == null || rolesHeader.isBlank()) {
            return Set.of("STUDENT");
        }
        Set<String> roles = Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .map(String::toUpperCase)
                .collect(Collectors.toUnmodifiableSet());
        return roles.isEmpty() ? Set.of("STUDENT") : roles;
    }
}
