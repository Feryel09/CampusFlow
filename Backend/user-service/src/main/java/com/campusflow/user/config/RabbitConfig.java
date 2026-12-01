package com.campusflow.user.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configuration RabbitMQ, active uniquement si campusflow.messaging.enabled=true. */
@Configuration
@ConditionalOnProperty(name = "campusflow.messaging.enabled", havingValue = "true")
public class RabbitConfig {

    public static final String EXCHANGE = "campusflow.events";

    /** Exchange de type topic : chaque service s'abonne aux clés qui l'intéressent (user.created, user.#, ...). */
    @Bean
    public TopicExchange campusflowExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Les messages sont envoyés en JSON (et non en sérialisation Java). */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
