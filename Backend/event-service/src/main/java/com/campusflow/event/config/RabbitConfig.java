package com.campusflow.event.config;

import com.campusflow.event.messaging.EventMessagePublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange campusflowEventsExchange() {
        return new TopicExchange(EventMessagePublisher.EXCHANGE, true, false);
    }

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter(ObjectMapper objectMapper) {
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public Queue eventMessagesDemoQueue() {
        return new Queue("event.messages.demo", true);
    }

    @Bean
    public Binding eventMessagesDemoBinding(Queue eventMessagesDemoQueue, TopicExchange campusflowEventsExchange) {
        return BindingBuilder.bind(eventMessagesDemoQueue).to(campusflowEventsExchange).with("#");
    }
}
