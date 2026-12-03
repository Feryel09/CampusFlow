package com.campusflow.lostfound.integration.event;

public interface LostFoundEventPublisher {
    void publish(LostFoundEvent event);
}
