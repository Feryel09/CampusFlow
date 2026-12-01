package com.campusflow.user.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envoie l'événement seulement APRÈS le commit de la transaction : si la base de données
 * refuse l'opération (rollback), aucun message n'est publié.
 */
@Component
public class UserEventListener {

    private static final Logger log = LoggerFactory.getLogger(UserEventListener.class);

    private final UserEventPublisher publisher;

    public UserEventListener(UserEventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onUserEvent(UserEvent event) {
        try {
            publisher.publish(event);
        } catch (Exception ex) {
            // Une panne du broker ne doit pas faire échouer l'opération métier déjà validée.
            log.error("Could not publish event {} for user {}", event.type().label(), event.userId(), ex);
        }
    }
}
