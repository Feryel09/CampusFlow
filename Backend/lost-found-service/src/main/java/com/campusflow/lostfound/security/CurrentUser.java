package com.campusflow.lostfound.security;

import java.util.Set;

public record CurrentUser(Long userId, Set<String> roles) {

    public CurrentUser {
        roles = Set.copyOf(roles);
    }

    public boolean isAdmin() {
        return roles.contains("ADMIN");
    }
}
