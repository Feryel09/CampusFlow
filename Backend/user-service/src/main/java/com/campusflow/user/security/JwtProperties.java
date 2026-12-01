package com.campusflow.user.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Propriétés campusflow.jwt.* de application.properties. */
@ConfigurationProperties(prefix = "campusflow.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
}
