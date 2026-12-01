package com.campusflow.user.event;

import com.campusflow.user.entity.User;
import com.campusflow.user.mapper.UserMapper;

import java.time.Instant;
import java.util.List;

/**
 * Message publié pour informer les autres microservices (Notification, Club, ...).
 * Il ne contient jamais de donnée sensible (pas de mot de passe).
 */
public record UserEvent(
        UserEventType type,
        Long userId,
        String email,
        String status,
        List<String> roles,
        Instant occurredAt
) {

    public static UserEvent of(UserEventType type, User user) {
        return new UserEvent(type, user.getId(), user.getEmail(), user.getStatus().name(),
                UserMapper.roleNames(user), Instant.now());
    }

    /** Événement émis quand un compte est supprimé. */
    public static UserEvent deleted(User user) {
        return new UserEvent(UserEventType.USER_DEACTIVATED, user.getId(), user.getEmail(), "DELETED",
                UserMapper.roleNames(user), Instant.now());
    }
}
