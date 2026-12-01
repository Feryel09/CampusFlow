package com.campusflow.event.messaging;

import java.time.LocalDateTime;

public record EventPublishedMessage(Long eventId, String title, String location, LocalDateTime startDate,
                                    LocalDateTime endDate, Long organizerId, Long categoryId) {
}
