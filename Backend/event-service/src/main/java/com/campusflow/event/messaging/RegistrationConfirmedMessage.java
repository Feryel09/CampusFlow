package com.campusflow.event.messaging;

import java.time.LocalDateTime;

public record RegistrationConfirmedMessage(Long registrationId, Long eventId, String eventTitle,
                                           Long studentId, LocalDateTime registeredAt) {
}
