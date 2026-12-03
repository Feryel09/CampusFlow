package com.campusflow.lostfound.repository;

import com.campusflow.lostfound.entity.Claim;
import com.campusflow.lostfound.entity.ClaimStatus;
import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.entity.LostAndFoundItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("local")
class ClaimRepositoryTest {

    @Autowired
    private LostAndFoundItemRepository itemRepository;
    @Autowired
    private ClaimRepository claimRepository;

    @Test
    void savesAndFindsClaimsByItemAndStatus() {
        LostAndFoundItem item = itemRepository.save(new LostAndFoundItem("Livre", "Livre de Java",
                "Livres", ItemType.FOUND, "Bibliotheque", 1L));
        Claim claim = claimRepository.save(new Claim(item, 2L, "C'est mon livre"));

        assertTrue(claimRepository.existsByObjet_Id(item.getId()));
        assertTrue(claimRepository.existsByObjet_IdAndUserIdAndStatut(
                item.getId(), 2L, ClaimStatus.PENDING));
        assertEquals(claim.getId(), claimRepository.findDetailedById(claim.getId()).orElseThrow().getId());
        assertEquals(item.getId(), claimRepository.findObjectIdByClaimId(claim.getId()).orElseThrow());
        assertEquals(1, claimRepository.findByObjet_IdAndStatut(item.getId(), ClaimStatus.PENDING).size());
    }
}
