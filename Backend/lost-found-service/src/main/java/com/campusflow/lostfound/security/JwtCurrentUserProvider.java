package com.campusflow.lostfound.security;

import com.campusflow.lostfound.exception.AuthenticationRequiredException;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
@Profile("integration")
public class JwtCurrentUserProvider implements CurrentUserProvider {

    @Override
    public CurrentUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new AuthenticationRequiredException("Authentification JWT requise");
        }
        Long userId = extractUserId(jwtAuthentication);
        Set<String> roles = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .collect(Collectors.toUnmodifiableSet());
        return new CurrentUser(userId, roles);
    }

    private Long extractUserId(JwtAuthenticationToken authentication) {
        Object userIdClaim = authentication.getToken().getClaims().get("userId");
        try {
            if (userIdClaim instanceof Number number) {
                return number.longValue();
            }
            if (userIdClaim != null) {
                return Long.parseLong(userIdClaim.toString());
            }
            return Long.parseLong(authentication.getToken().getSubject());
        } catch (NumberFormatException | NullPointerException exception) {
            throw new AuthenticationRequiredException("Le JWT ne contient pas d'identifiant utilisateur valide");
        }
    }
}
