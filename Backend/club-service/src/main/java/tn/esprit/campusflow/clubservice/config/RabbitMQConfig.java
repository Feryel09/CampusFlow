package tn.esprit.campusflow.clubservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    @Bean
    public TopicExchange campusFlowExchange(@Value("${campusflow.rabbitmq.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }
}
