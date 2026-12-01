package com.campusflow.user.service;

import com.campusflow.user.entity.*;
import com.campusflow.user.repository.PermissionRepository;
import com.campusflow.user.repository.RoleRepository;
import com.campusflow.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Données de départ, créées au démarrage si elles n'existent pas encore (opération idempotente) :
 * permissions, rôles (ADMIN / STUDENT / CLUB_PRESIDENT) et un compte administrateur.
 */
@Service
public class BootstrapService {

    private static final Logger log = LoggerFactory.getLogger(BootstrapService.class);

    private static final Map<String, String> PERMISSIONS = new LinkedHashMap<>();
    private static final Map<RoleName, List<String>> ROLE_PERMISSIONS = new EnumMap<>(RoleName.class);
    private static final Map<RoleName, String> ROLE_DESCRIPTIONS = new EnumMap<>(RoleName.class);

    static {
        // Permissions de l'étudiant
        PERMISSIONS.put("EVENT_REGISTER", "S'inscrire à un événement");
        PERMISSIONS.put("CLUB_JOIN", "Demander à rejoindre un club");
        PERMISSIONS.put("RESERVATION_REQUEST", "Demander la réservation d'une salle");
        PERMISSIONS.put("RIDE_PROPOSE", "Proposer un covoiturage");
        PERMISSIONS.put("RIDE_BOOK", "Réserver une place de covoiturage");
        PERMISSIONS.put("LOSTFOUND_DECLARE", "Déclarer un objet perdu ou trouvé");
        PERMISSIONS.put("LOSTFOUND_CLAIM", "Réclamer un objet trouvé");
        // Permissions du président de club
        PERMISSIONS.put("CLUB_CREATE", "Créer un club et ses activités");
        PERMISSIONS.put("CLUB_MEMBERSHIP_MANAGE", "Accepter ou refuser les demandes d'adhésion");
        PERMISSIONS.put("EVENT_CREATE", "Créer un événement");
        // Permissions de l'administrateur
        PERMISSIONS.put("USER_MANAGE", "Gérer les utilisateurs");
        PERMISSIONS.put("ROLE_MANAGE", "Gérer les rôles et les permissions");
        PERMISSIONS.put("ROOM_MANAGE", "Gérer les salles");
        PERMISSIONS.put("RESERVATION_MANAGE", "Confirmer ou refuser les réservations");
        PERMISSIONS.put("EVENT_MANAGE", "Superviser les événements");

        List<String> student = List.of("EVENT_REGISTER", "CLUB_JOIN", "RESERVATION_REQUEST",
                "RIDE_PROPOSE", "RIDE_BOOK", "LOSTFOUND_DECLARE", "LOSTFOUND_CLAIM");
        ROLE_PERMISSIONS.put(RoleName.STUDENT, student);

        List<String> president = new java.util.ArrayList<>(student);
        president.addAll(List.of("CLUB_CREATE", "CLUB_MEMBERSHIP_MANAGE", "EVENT_CREATE"));
        ROLE_PERMISSIONS.put(RoleName.CLUB_PRESIDENT, president);

        ROLE_PERMISSIONS.put(RoleName.ADMIN, List.copyOf(PERMISSIONS.keySet()));

        ROLE_DESCRIPTIONS.put(RoleName.STUDENT, "Étudiant");
        ROLE_DESCRIPTIONS.put(RoleName.CLUB_PRESIDENT, "Président de club");
        ROLE_DESCRIPTIONS.put(RoleName.ADMIN, "Administrateur");
    }

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public BootstrapService(PermissionRepository permissionRepository, RoleRepository roleRepository,
                            UserRepository userRepository, PasswordEncoder passwordEncoder,
                            @Value("${campusflow.admin.email:}") String adminEmail,
                            @Value("${campusflow.admin.password:}") String adminPassword) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Transactional
    public void seed() {
        PERMISSIONS.forEach((name, description) -> {
            if (!permissionRepository.existsByName(name)) {
                permissionRepository.save(new Permission(name, description));
            }
        });

        for (RoleName roleName : RoleName.values()) {
            if (!roleRepository.existsByName(roleName)) {
                Role role = new Role(roleName, ROLE_DESCRIPTIONS.get(roleName));
                for (String permissionName : ROLE_PERMISSIONS.get(roleName)) {
                    permissionRepository.findByName(permissionName).ifPresent(role.getPermissions()::add);
                }
                roleRepository.save(role);
                log.info("Role {} created with {} permissions", roleName, role.getPermissions().size());
            }
        }

        if (!adminEmail.isBlank() && !adminPassword.isBlank()
                && !userRepository.existsByEmailIgnoreCase(adminEmail)) {
            User admin = new User(adminEmail.trim().toLowerCase(), passwordEncoder.encode(adminPassword));
            admin.setProfile(new Profile("Admin", "CampusFlow"));
            admin.addRole(roleRepository.findByName(RoleName.ADMIN).orElseThrow());
            userRepository.save(admin);
            log.info("Administrator account {} created", adminEmail);
        }
    }
}
