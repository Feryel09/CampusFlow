package com.campusflow.lostfound.service;

import com.campusflow.lostfound.dto.ClaimResponse;
import com.campusflow.lostfound.dto.CreateClaimRequest;
import com.campusflow.lostfound.entity.Claim;
import com.campusflow.lostfound.entity.ClaimStatus;
import com.campusflow.lostfound.entity.ItemStatus;
import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.entity.LostAndFoundItem;
import com.campusflow.lostfound.exception.BusinessConflictException;
import com.campusflow.lostfound.exception.ForbiddenOperationException;
import com.campusflow.lostfound.integration.event.LostFoundEventPublisher;
import com.campusflow.lostfound.integration.user.UserVerificationPort;
import com.campusflow.lostfound.mapper.ClaimMapper;
import com.campusflow.lostfound.repository.ClaimRepository;
import com.campusflow.lostfound.repository.LostAndFoundItemRepository;
import com.campusflow.lostfound.security.CurrentUser;
import com.campusflow.lostfound.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock
    private ClaimRepository claimRepository;
    @Mock
    private LostAndFoundItemRepository itemRepository;
    @Mock
    private UserVerificationPort userVerification;
    @Mock
    private CurrentUserProvider currentUserProvider;
    @Mock
    private LostFoundEventPublisher eventPublisher;

    private ClaimService service;

    @BeforeEach
    void setUp() {
        service = new ClaimService(claimRepository, itemRepository, userVerification,
                currentUserProvider, eventPublisher, new ClaimMapper());
    }

    @Test
    void createCreatesPendingClaimAndPublishesEvent() {
        LostAndFoundItem item = item(ItemType.FOUND);
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(2L, Set.of("STUDENT")));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));
        when(claimRepository.existsByObjet_IdAndUserIdAndStatut(10L, 2L, ClaimStatus.PENDING)).thenReturn(false);
        when(claimRepository.save(any())).thenAnswer(invocation -> {
            Claim claim = invocation.getArgument(0);
            ReflectionTestUtils.setField(claim, "id", 20L);
            return claim;
        });

        ClaimResponse response = service.create(10L, new CreateClaimRequest("C'est mon objet"));

        assertEquals(20L, response.id());
        assertEquals(ClaimStatus.PENDING, response.statut());
        assertEquals(10L, response.objetId());
        verify(eventPublisher).publish(argThat(event -> event.eventType().equals("ClaimSubmitted")
                && event.recipientUserId().equals(1L)));
    }

    @Test
    void createRejectsLostItem() {
        LostAndFoundItem item = item(ItemType.LOST);
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(2L, Set.of("STUDENT")));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));

        assertThrows(BusinessConflictException.class,
                () -> service.create(10L, new CreateClaimRequest("Message")));
    }

    @Test
    void createRejectsSelfClaim() {
        LostAndFoundItem item = item(ItemType.FOUND);
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(1L, Set.of("STUDENT")));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));

        assertThrows(BusinessConflictException.class,
                () -> service.create(10L, new CreateClaimRequest("Message")));
    }

    @Test
    void createRejectsDuplicatePendingClaim() {
        LostAndFoundItem item = item(ItemType.FOUND);
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(2L, Set.of("STUDENT")));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));
        when(claimRepository.existsByObjet_IdAndUserIdAndStatut(10L, 2L, ClaimStatus.PENDING)).thenReturn(true);

        assertThrows(BusinessConflictException.class,
                () -> service.create(10L, new CreateClaimRequest("Message")));
    }

    @Test
    void acceptUpdatesItemAndRejectsOtherClaims() {
        LostAndFoundItem item = item(ItemType.FOUND);
        Claim accepted = claim(item, 2L, 20L);
        Claim other = claim(item, 3L, 21L);
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(1L, Set.of("STUDENT")));
        when(claimRepository.findObjectIdByClaimId(20L)).thenReturn(Optional.of(10L));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));
        when(claimRepository.findDetailedById(20L)).thenReturn(Optional.of(accepted));
        when(claimRepository.findByObjet_IdAndStatut(10L, ClaimStatus.PENDING)).thenReturn(List.of(other));

        ClaimResponse response = service.accept(20L);

        assertEquals(ClaimStatus.ACCEPTED, response.statut());
        assertEquals(ItemStatus.CLAIMED, item.getStatut());
        assertEquals(ClaimStatus.REJECTED, other.getStatut());
    }

    @Test
    void acceptRejectsANonOwner() {
        LostAndFoundItem item = item(ItemType.FOUND);
        Claim claim = claim(item, 2L, 20L);
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(99L, Set.of("STUDENT")));
        when(claimRepository.findObjectIdByClaimId(20L)).thenReturn(Optional.of(10L));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));
        when(claimRepository.findDetailedById(20L)).thenReturn(Optional.of(claim));

        assertThrows(ForbiddenOperationException.class, () -> service.accept(20L));
    }

    @Test
    void rejectKeepsItemOpen() {
        LostAndFoundItem item = item(ItemType.FOUND);
        Claim claim = claim(item, 2L, 20L);
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(1L, Set.of("STUDENT")));
        when(claimRepository.findObjectIdByClaimId(20L)).thenReturn(Optional.of(10L));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));
        when(claimRepository.findDetailedById(20L)).thenReturn(Optional.of(claim));

        ClaimResponse response = service.reject(20L);

        assertEquals(ClaimStatus.REJECTED, response.statut());
        assertEquals(ItemStatus.OPEN, item.getStatut());
    }

    @Test
    void secondAcceptIsRejected() {
        LostAndFoundItem item = item(ItemType.FOUND);
        Claim claim = claim(item, 2L, 20L);
        claim.accept();
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(1L, Set.of("STUDENT")));
        when(claimRepository.findObjectIdByClaimId(20L)).thenReturn(Optional.of(10L));
        when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));
        when(claimRepository.findDetailedById(20L)).thenReturn(Optional.of(claim));

        assertThrows(BusinessConflictException.class, () -> service.accept(20L));
    }

    private LostAndFoundItem item(ItemType type) {
        LostAndFoundItem item = new LostAndFoundItem("Telephone", "Description", "Electronique",
                type, "Hall", 1L);
        ReflectionTestUtils.setField(item, "id", 10L);
        return item;
    }

    private Claim claim(LostAndFoundItem item, Long userId, Long id) {
        Claim claim = new Claim(item, userId, "Message");
        ReflectionTestUtils.setField(claim, "id", id);
        return claim;
    }
}
