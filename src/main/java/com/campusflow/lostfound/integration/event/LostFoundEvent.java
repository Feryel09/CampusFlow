package com.campusflow.lostfound.integration.event;

import com.campusflow.lostfound.entity.Claim;
import com.campusflow.lostfound.entity.LostAndFoundItem;

import java.time.Instant;
import java.util.UUID;

public record LostFoundEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        Long objectId,
        Long claimId,
        Long userId,
        Long recipientUserId,
        String itemType,
        String titre) {

    public static LostFoundEvent itemReported(LostAndFoundItem item) {
        String eventType = switch (item.getType()) {
            case LOST -> "LostItemReported";
            case FOUND -> "FoundItemReported";
        };
        return new LostFoundEvent(UUID.randomUUID(), eventType, Instant.now(), item.getId(), null,
                item.getUserId(), null, item.getType().name(), item.getTitre());
    }

    public static LostFoundEvent claimSubmitted(Claim claim) {
        LostAndFoundItem item = claim.getObjet();
        return new LostFoundEvent(UUID.randomUUID(), "ClaimSubmitted", Instant.now(), item.getId(),
                claim.getId(), claim.getUserId(), item.getUserId(), item.getType().name(), item.getTitre());
    }
}
