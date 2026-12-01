package com.campusflow.user.security;

import com.campusflow.user.entity.Permission;
import com.campusflow.user.entity.User;
import com.campusflow.user.entity.UserRole;
import com.campusflow.user.repository.UserRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Set;

/** Charge un utilisateur depuis la base et construit ses autorités : ROLE_xxx + permissions. */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User " + email + " not found"));
        return toPrincipal(user);
    }

    @Transactional(readOnly = true)
    public UserPrincipal loadById(Long id) throws UsernameNotFoundException {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User " + id + " not found"));
        return toPrincipal(user);
    }

    private UserPrincipal toPrincipal(User user) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        for (UserRole userRole : user.getUserRoles()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + userRole.getRole().getName().name()));
            for (Permission permission : userRole.getRole().getPermissions()) {
                authorities.add(new SimpleGrantedAuthority(permission.getName()));
            }
        }
        return new UserPrincipal(user.getId(), user.getEmail(), user.getPasswordHash(), user.getStatus(), authorities);
    }
}
