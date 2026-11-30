package tn.esprit.campusflow.clubservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tn.esprit.campusflow.clubservice.exception.ResourceNotFoundException;

@Component
public class UserServiceClient {
    private final RestClient restClient;

    public UserServiceClient(RestClient.Builder builder,
                             @Value("${campusflow.user-service.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public void verifyUserExists(Long userId) {
        try {
            restClient.get()
                    .uri("/api/users/{id}", userId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new ResourceNotFoundException("Utilisateur " + userId + " introuvable dans User Service");
                        }
                        throw new IllegalStateException("User Service a refuse la verification : " + response.getStatusCode());
                    })
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ResourceNotFoundException("Utilisateur " + userId + " introuvable dans User Service");
            }
            throw new IllegalStateException("Erreur lors de l'appel au User Service : " + ex.getStatusCode());
        }
    }
}
