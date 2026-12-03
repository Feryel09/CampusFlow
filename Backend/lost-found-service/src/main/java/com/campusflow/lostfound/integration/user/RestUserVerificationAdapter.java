package com.campusflow.lostfound.integration.user;

import com.campusflow.lostfound.exception.ExternalServiceException;
import com.campusflow.lostfound.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
@Profile("integration")
public class RestUserVerificationAdapter implements UserVerificationPort {

    private final RestTemplate userRestTemplate;
    private final String baseUrl;

    public RestUserVerificationAdapter(RestTemplate userRestTemplate,
                                       @Value("${app.user-service.base-url}") String baseUrl) {
        this.userRestTemplate = userRestTemplate;
        this.baseUrl = baseUrl;
    }

    @Override
    public void verifyUserExists(Long userId) {
        try {
            HttpHeaders headers = new HttpHeaders();
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (authorization != null && !authorization.isBlank()) {
                    headers.set(HttpHeaders.AUTHORIZATION, authorization);
                }
            }
            UserAccountResponse response = userRestTemplate.exchange(baseUrl + "/api/users/{id}",
                    HttpMethod.GET, new HttpEntity<>(headers), UserAccountResponse.class, userId).getBody();
            if (response == null) {
                throw new ExternalServiceException("Reponse vide du User Service");
            }
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResourceNotFoundException("Utilisateur introuvable : " + userId);
        } catch (RestClientException exception) {
            throw new ExternalServiceException("User Service indisponible", exception);
        }
    }

    public record UserAccountResponse(Long id, String status) {
    }
}
