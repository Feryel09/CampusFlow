package com.campusflow.user.mapper;

import com.campusflow.user.dto.*;
import com.campusflow.user.entity.*;

import java.util.Comparator;
import java.util.List;

/** Convertit entre entités et DTO (même principe que CandidatMapper du cours). */
public final class UserMapper {

    private UserMapper() {
    }

    // ---------- StudentProfile ----------
    public static StudentProfile toEntity(StudentProfileRequest request) {
        return new StudentProfile(request.studentNumber(), request.major(), request.studyLevel());
    }

    public static void updateEntity(StudentProfile entity, StudentProfileRequest request) {
        entity.setStudentNumber(request.studentNumber());
        entity.setMajor(request.major());
        entity.setStudyLevel(request.studyLevel());
    }

    public static StudentProfileResponse toResponse(StudentProfile entity) {
        if (entity == null) {
            return null;
        }
        return new StudentProfileResponse(entity.getId(), entity.getStudentNumber(),
                entity.getMajor(), entity.getStudyLevel());
    }

    // ---------- Profile ----------
    public static void updateEntity(Profile profile, ProfileRequest request) {
        profile.setFirstName(request.firstName());
        profile.setLastName(request.lastName());
        profile.setPhone(request.phone());
        profile.setBio(request.bio());
        profile.setAvatarUrl(request.avatarUrl());
    }

    public static ProfileResponse toResponse(Profile profile) {
        if (profile == null) {
            return null;
        }
        return new ProfileResponse(profile.getId(), profile.getFirstName(), profile.getLastName(),
                profile.getPhone(), profile.getBio(), profile.getAvatarUrl(),
                toResponse(profile.getStudentProfile()));
    }

    // ---------- User ----------
    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getStatus(), roleNames(user),
                toResponse(user.getProfile()), user.getCreatedAt(), user.getUpdatedAt());
    }

    public static List<String> roleNames(User user) {
        return user.getUserRoles().stream()
                .map(ur -> ur.getRole().getName().name())
                .sorted()
                .toList();
    }

    // ---------- Role / Permission ----------
    public static RoleResponse toResponse(Role role) {
        List<String> permissions = role.getPermissions().stream()
                .map(Permission::getName)
                .sorted(Comparator.naturalOrder())
                .toList();
        return new RoleResponse(role.getId(), role.getName(), role.getDescription(), permissions);
    }

    public static PermissionResponse toResponse(Permission permission) {
        return new PermissionResponse(permission.getId(), permission.getName(), permission.getDescription());
    }
}
