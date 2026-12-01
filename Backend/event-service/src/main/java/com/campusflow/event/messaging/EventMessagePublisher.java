package com.campusflow.event.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class EventMessagePublisher {

    public static final String EXCHANGE = "campusflow.events";
    public static final String EVENT_PUBLISHED = "event.published";
    public static final String EVENT_CANCELLED = "event.cancelled";
    public static final String REGISTRATION_CONFIRMED = "registration.confirmed";

    private static final Logger log = LoggerFactory.getLogger(EventMessagePublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public EventMessagePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishEventPublished(EventPublishedMessage message) {
        publish(EVENT_PUBLISHED, message);
    }

    public void publishEventCancelled(EventCancelledMessage message) {
        publish(EVENT_CANCELLED, message);
    }

    public void publishRegistrationConfirmed(RegistrationConfirmedMessage message) {
        publish(REGISTRATION_CONFIRMED, message);
    }

    private void publish(String routingKey, Object message) {
        Runnable send = () -> {
            try {
                rabbitTemplate.convertAndSend(EXCHANGE, routingKey, message);
            } catch (AmqpException ex) {
                log.warn("Could not publish RabbitMQ message with routing key {}", routingKey, ex);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }
}
