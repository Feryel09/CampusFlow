package com.campusflow.user.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Publisher par défaut (campusflow.messaging.enabled=false) : écrit l'événement dans les logs. */
@Component
@ConditionalOnProperty(name = "campusflow.messaging.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingUserEventPublisher implements UserEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingUserEventPublisher.class);

    @Override
    public void publish(UserEvent event) {
        log.info("[EVENT] {} userId={} email={} status={} roles={}",
                event.type().label(), event.userId(), event.email(), event.status(), event.roles());
    }
}
