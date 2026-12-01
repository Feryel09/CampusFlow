package com.campusflow.user.service;

import com.campusflow.user.dto.AuthResponse;
import com.campusflow.user.dto.LoginRequest;
import com.campusflow.user.dto.RegisterRequest;
import com.campusflow.user.dto.UserResponse;
import com.campusflow.user.entity.Profile;
import com.campusflow.user.entity.Role;
import com.campusflow.user.entity.RoleName;
import com.campusflow.user.entity.User;
import com.campusflow.user.entity.UserStatus;
import com.campusflow.user.event.UserEvent;
import com.campusflow.user.event.UserEventType;
import com.campusflow.user.exception.ConflictException;
import com.campusflow.user.exception.ForbiddenException;
import com.campusflow.user.exception.UnauthorizedException;
import com.campusflow.user.mapper.UserMapper;
import com.campusflow.user.repository.RoleRepository;
import com.campusflow.user.repository.StudentProfileRepository;
import com.campusflow.user.repository.UserRepository;
import com.campusflow.user.security.JwtService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Inscription et connexion. */
@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ApplicationEventPublisher events;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       StudentProfileRepository studentProfileRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.events = events;
    }

    /** POST /api/users/register : crée le compte, son profil et lui donne le rôle STUDENT. */
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A user with email " + email + " already exists");
        }
        if (request.studentProfile() != null
                && studentProfileRepository.existsByStudentNumber(request.studentProfile().studentNumber())) {
            throw new ConflictException("Student number " + request.studentProfile().studentNumber()
                    + " is already registered");
        }

        User user = new User(email, passwordEncoder.encode(request.password()));
        Profile profile = new Profile(request.firstName(), request.lastName());
        profile.setPhone(request.phone());
        if (request.studentProfile() != null) {
            profile.setStudentProfile(UserMapper.toEntity(request.studentProfile()));
        }
        user.setProfile(profile);

        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseThrow(() -> new IllegalStateException("Role STUDENT is missing: roles are created at startup"));
        user.addRole(studentRole);

        User saved = userRepository.save(user);
        events.publishEvent(UserEvent.of(UserEventType.USER_CREATED, saved));
        return UserMapper.toResponse(saved);
    }

    /** POST /api/users/login : vérifie les identifiants et retourne un JWT. */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalize(request.email()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        // Même message pour "email inconnu" et "mauvais mot de passe" : on ne révèle pas quels comptes existent.
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenException("Account is " + user.getStatus() + ": login is not allowed");
        }
        return new AuthResponse(jwtService.generateToken(user), "Bearer",
                jwtService.getExpirationSeconds(), UserMapper.toResponse(user));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
