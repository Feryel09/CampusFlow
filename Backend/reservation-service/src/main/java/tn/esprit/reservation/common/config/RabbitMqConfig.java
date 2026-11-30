package tn.esprit.reservation.common.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "campusflow.events.publisher-enabled", havingValue = "true")
public class RabbitMqConfig {

    @Bean
    public TopicExchange campusFlowExchange(@Value("${campusflow.events.exchange}") String exchangeName) {
        return new TopicExchange(exchangeName, true, false);
    }
}
