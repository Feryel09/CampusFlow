package com.campusflow.user.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Utilisé dans @PreAuthorize : @userSecurity.isSelf(#id, authentication). */
@Component("userSecurity")
public class UserSecurity {

    public boolean isSelf(Long userId, Authentication authentication) {
        return authentication != null
                && authentication.getPrincipal() instanceof UserPrincipal principal
                && principal.getId().equals(userId);
    }
}
