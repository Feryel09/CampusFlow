package com.campusflow.lostfound.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
@Profile("integration")
public class UserClientConfig {

    @Bean
    RestTemplate userRestTemplate(RestTemplateBuilder builder,
                                  @Value("${app.user-service.connect-timeout:2s}") Duration connectTimeout,
                                  @Value("${app.user-service.read-timeout:3s}") Duration readTimeout) {
        return builder
                .setConnectTimeout(connectTimeout)
                .setReadTimeout(readTimeout)
                .build();
    }
}
