package com.campusflow.event.service;

import com.campusflow.event.client.UserClient;
import com.campusflow.event.exception.ResourceNotFoundException;
import com.campusflow.event.exception.ServiceUnavailableException;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class UserVerificationService {

    private final UserClient userClient;
    private final boolean verificationEnabled;

    public UserVerificationService(UserClient userClient,
                                   @Value("${event.user-service.verification-enabled:true}") boolean verificationEnabled) {
        this.userClient = userClient;
        this.verificationEnabled = verificationEnabled;
    }

    public void checkUserExists(Long userId, String role) {
        if (!verificationEnabled) {
            return;
        }
        try {
            userClient.getUser(userId);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("User " + userId + " not found");
        } catch (FeignException ex) {
            throw new ServiceUnavailableException("User Service is unavailable while verifying " + role
                    + " " + userId, ex);
        }
    }
}
