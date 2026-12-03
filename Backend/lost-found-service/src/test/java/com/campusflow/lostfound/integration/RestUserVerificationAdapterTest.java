package com.campusflow.lostfound.integration;

import com.campusflow.lostfound.exception.ExternalServiceException;
import com.campusflow.lostfound.exception.ResourceNotFoundException;
import com.campusflow.lostfound.integration.user.RestUserVerificationAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestUserVerificationAdapterTest {

    private MockRestServiceServer server;
    private RestUserVerificationAdapter adapter;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.createServer(restTemplate);
        adapter = new RestUserVerificationAdapter(restTemplate, "http://localhost:8081");
    }

    @Test
    void acceptsAnExistingUser() {
        server.expect(requestTo("http://localhost:8081/api/users/7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":7,\"status\":\"ACTIVE\"}", MediaType.APPLICATION_JSON));

        assertDoesNotThrow(() -> adapter.verifyUserExists(7L));
        server.verify();
    }

    @Test
    void mapsMissingUserToNotFound() {
        server.expect(requestTo("http://localhost:8081/api/users/99"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(ResourceNotFoundException.class, () -> adapter.verifyUserExists(99L));
    }

    @Test
    void mapsUserServiceFailureToServiceUnavailable() {
        server.expect(requestTo("http://localhost:8081/api/users/7"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(ExternalServiceException.class, () -> adapter.verifyUserExists(7L));
    }
}
