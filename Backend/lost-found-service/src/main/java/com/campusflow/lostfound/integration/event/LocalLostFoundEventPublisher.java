package com.campusflow.lostfound.integration.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class LocalLostFoundEventPublisher implements LostFoundEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(LocalLostFoundEventPublisher.class);

    @Override
    public void publish(LostFoundEvent event) {
        LOGGER.info("Evenement local {} objectId={} claimId={} recipientUserId={}",
                event.eventType(), event.objectId(), event.claimId(), event.recipientUserId());
    }
}
