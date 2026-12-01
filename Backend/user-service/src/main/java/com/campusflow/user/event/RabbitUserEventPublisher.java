package com.campusflow.user.event;

import com.campusflow.user.config.RabbitConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Publie les événements dans l'exchange topic "campusflow.events" (campusflow.messaging.enabled=true). */
@Component
@ConditionalOnProperty(name = "campusflow.messaging.enabled", havingValue = "true")
public class RabbitUserEventPublisher implements UserEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitUserEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publish(UserEvent event) {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, event.type().routingKey(), event);
    }
}
