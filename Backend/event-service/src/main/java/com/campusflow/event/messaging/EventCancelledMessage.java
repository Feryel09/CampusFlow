package com.campusflow.event.messaging;

import java.time.LocalDateTime;
import java.util.List;

public record EventCancelledMessage(Long eventId, String title, LocalDateTime cancelledAt,
                                    List<Long> studentIds) {
}
