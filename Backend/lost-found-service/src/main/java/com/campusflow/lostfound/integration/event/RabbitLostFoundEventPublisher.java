package com.campusflow.lostfound.integration.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("integration")
public class RabbitLostFoundEventPublisher implements LostFoundEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;

    public RabbitLostFoundEventPublisher(RabbitTemplate rabbitTemplate,
                                         @Value("${app.rabbitmq.exchange}") String exchange,
                                         @Value("${app.rabbitmq.routing-key}") String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    @Override
    public void publish(LostFoundEvent event) {
        rabbitTemplate.convertAndSend(exchange, routingKey, event);
    }
}
