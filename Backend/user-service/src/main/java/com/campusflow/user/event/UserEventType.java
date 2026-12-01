package com.campusflow.user.event;

import com.fasterxml.jackson.annotation.JsonValue;

/** Les 4 événements publiés par le User Service (voir présentation, slide 19). */
public enum UserEventType {

    USER_CREATED("UserCreated", "user.created"),
    USER_UPDATED("UserUpdated", "user.updated"),
    USER_DEACTIVATED("UserDeactivated", "user.deactivated"),
    USER_ROLE_CHANGED("UserRoleChanged", "user.role.changed");

    private final String label;
    private final String routingKey;

    UserEventType(String label, String routingKey) {
        this.label = label;
        this.routingKey = routingKey;
    }

    /** Valeur écrite dans le JSON du message. */
    @JsonValue
    public String label() {
        return label;
    }

    /** Clé de routage RabbitMQ (exchange de type topic). */
    public String routingKey() {
        return routingKey;
    }
}
