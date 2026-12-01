package com.campusflow.user.event;

/** Abstraction du canal de publication : logs (par défaut) ou RabbitMQ. */
public interface UserEventPublisher {

    void publish(UserEvent event);
}
