package tn.esprit.campusflow.clubservice.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;

@Component
public class ClubEventPublisher {
    private final RabbitTemplate rabbitTemplate;
    private final String exchange;

    public ClubEventPublisher(RabbitTemplate rabbitTemplate,
                              @Value("${campusflow.rabbitmq.exchange}") String exchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
    }

    public void publish(String eventName, Map<String, Object> data) {
        data.put("event", eventName);
        data.put("occurredAt", LocalDateTime.now().toString());
        rabbitTemplate.convertAndSend(exchange, eventName, data);
    }
}
