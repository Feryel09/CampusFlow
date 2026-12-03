package com.campusflow.lostfound.integration;

import com.campusflow.lostfound.entity.Claim;
import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.entity.LostAndFoundItem;
import com.campusflow.lostfound.integration.event.LostFoundEvent;
import com.campusflow.lostfound.integration.event.RabbitLostFoundEventPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitLostFoundEventPublisherTest {

    @Test
    void publishesItemEventsAndClaimEvent() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitLostFoundEventPublisher publisher = new RabbitLostFoundEventPublisher(
                rabbitTemplate, "campusflow.events", "lost-found.events");
        LostAndFoundItem lost = item(ItemType.LOST);
        LostAndFoundItem found = item(ItemType.FOUND);
        Claim claim = new Claim(found, 2L, "Message");
        ReflectionTestUtils.setField(claim, "id", 20L);

        LostFoundEvent lostEvent = LostFoundEvent.itemReported(lost);
        LostFoundEvent foundEvent = LostFoundEvent.itemReported(found);
        LostFoundEvent claimEvent = LostFoundEvent.claimSubmitted(claim);
        publisher.publish(lostEvent);
        publisher.publish(foundEvent);
        publisher.publish(claimEvent);

        assertEquals("LostItemReported", lostEvent.eventType());
        assertEquals("FoundItemReported", foundEvent.eventType());
        assertEquals("ClaimSubmitted", claimEvent.eventType());
        assertEquals(1L, claimEvent.recipientUserId());
        verify(rabbitTemplate).convertAndSend("campusflow.events", "lost-found.events", lostEvent);
        verify(rabbitTemplate).convertAndSend("campusflow.events", "lost-found.events", foundEvent);
        verify(rabbitTemplate).convertAndSend("campusflow.events", "lost-found.events", claimEvent);
    }

    private LostAndFoundItem item(ItemType type) {
        LostAndFoundItem item = new LostAndFoundItem("Telephone", "Description", "Electronique",
                type, "Hall", 1L);
        ReflectionTestUtils.setField(item, "id", 10L);
        return item;
    }
}
