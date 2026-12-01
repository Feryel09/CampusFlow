package com.campusflow.user.service;

import com.campusflow.user.dto.*;
import com.campusflow.user.entity.*;
import com.campusflow.user.event.UserEvent;
import com.campusflow.user.event.UserEventType;
import com.campusflow.user.exception.ConflictException;
import com.campusflow.user.exception.ForbiddenException;
import com.campusflow.user.exception.ResourceNotFoundException;
import com.campusflow.user.mapper.UserMapper;
import com.campusflow.user.repository.RoleRepository;
import com.campusflow.user.repository.StudentProfileRepository;
import com.campusflow.user.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** CRUD des utilisateurs, profils, rôles et statut des comptes. */
@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ApplicationEventPublisher events;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                       StudentProfileRepository studentProfileRepository, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.events = events;
    }

    // ------------------------------------------------------------------ utilisateurs

    @Transactional(readOnly = true)
    public List<UserResponse> findAll(UserStatus status) {
        List<User> users = status == null ? userRepository.findAll() : userRepository.findByStatus(status);
        return users.stream().map(UserMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserMapper.toResponse(getUser(id));
    }

    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = getUser(id);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("A user with email " + email + " already exists");
        }
        user.setEmail(email);
        User saved = userRepository.saveAndFlush(user);
        events.publishEvent(UserEvent.of(UserEventType.USER_UPDATED, saved));
        return UserMapper.toResponse(saved);
    }

    public void delete(Long id) {
        User user = getUser(id);
        UserEvent event = UserEvent.deleted(user); // construit avant la suppression
        userRepository.delete(user);               // cascade : profil, profil étudiant, rôles
        events.publishEvent(event);
    }

    // ------------------------------------------------------------------ profil

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long id) {
        User user = getUser(id);
        if (user.getProfile() == null) {
            throw new ResourceNotFoundException("Profile of user", id);
        }
        return UserMapper.toResponse(user.getProfile());
    }

    public ProfileResponse updateProfile(Long id, ProfileRequest request) {
        User user = getUser(id);
        Profile profile = user.getProfile();
        if (profile == null) {
            profile = new Profile();
            user.setProfile(profile);
        }
        UserMapper.updateEntity(profile, request);

        StudentProfileRequest studentRequest = request.studentProfile();
        if (studentRequest != null) {
            StudentProfile student = profile.getStudentProfile();
            boolean taken = student == null
                    ? studentProfileRepository.existsByStudentNumber(studentRequest.studentNumber())
                    : studentProfileRepository.existsByStudentNumberAndIdNot(studentRequest.studentNumber(), student.getId());
            if (taken) {
                throw new ConflictException("Student number " + studentRequest.studentNumber()
                        + " is already registered");
            }
            if (student == null) {
                profile.setStudentProfile(UserMapper.toEntity(studentRequest));
            } else {
                UserMapper.updateEntity(student, studentRequest);
            }
        }
        User saved = userRepository.saveAndFlush(user);
        events.publishEvent(UserEvent.of(UserEventType.USER_UPDATED, saved));
        return UserMapper.toResponse(saved.getProfile());
    }

    // ------------------------------------------------------------------ rôles

    @Transactional(readOnly = true)
    public List<RoleResponse> getRoles(Long id) {
        return getUser(id).getUserRoles().stream()
                .map(userRole -> UserMapper.toResponse(userRole.getRole()))
                .sorted((a, b) -> a.name().compareTo(b.name()))
                .toList();
    }

    public UserResponse assignRole(Long id, RoleName roleName) {
        User user = getUser(id);
        if (user.hasRole(roleName)) {
            throw new ConflictException("User " + id + " already has role " + roleName);
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role " + roleName + " not found"));
        user.addRole(role);
        User saved = userRepository.saveAndFlush(user);
        events.publishEvent(UserEvent.of(UserEventType.USER_ROLE_CHANGED, saved));
        return UserMapper.toResponse(saved);
    }

    public UserResponse removeRole(Long id, RoleName roleName, Long currentUserId) {
        User user = getUser(id);
        if (id.equals(currentUserId) && roleName == RoleName.ADMIN) {
            throw new ForbiddenException("You cannot remove your own ADMIN role");
        }
        if (!user.removeRole(roleName)) {
            throw new ResourceNotFoundException("User " + id + " does not have role " + roleName);
        }
        User saved = userRepository.saveAndFlush(user);
        events.publishEvent(UserEvent.of(UserEventType.USER_ROLE_CHANGED, saved));
        return UserMapper.toResponse(saved);
    }

    // ------------------------------------------------------------------ statut

    /** Active, désactive ou suspend un compte. Un administrateur ne peut pas modifier son propre statut. */
    public UserResponse changeStatus(Long id, UserStatus newStatus, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw new ForbiddenException("You cannot change the status of your own account");
        }
        User user = getUser(id);
        user.setStatus(newStatus);
        User saved = userRepository.saveAndFlush(user);
        UserEventType type = newStatus == UserStatus.ACTIVE ? UserEventType.USER_UPDATED : UserEventType.USER_DEACTIVATED;
        events.publishEvent(UserEvent.of(type, saved));
        return UserMapper.toResponse(saved);
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
