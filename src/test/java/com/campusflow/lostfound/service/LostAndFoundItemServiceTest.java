package com.campusflow.lostfound.service;

import com.campusflow.lostfound.dto.CreateItemRequest;
import com.campusflow.lostfound.dto.ItemResponse;
import com.campusflow.lostfound.dto.UpdateItemRequest;
import com.campusflow.lostfound.entity.ItemStatus;
import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.entity.LostAndFoundItem;
import com.campusflow.lostfound.exception.BusinessConflictException;
import com.campusflow.lostfound.exception.ForbiddenOperationException;
import com.campusflow.lostfound.integration.event.LostFoundEventPublisher;
import com.campusflow.lostfound.integration.user.UserVerificationPort;
import com.campusflow.lostfound.mapper.ItemMapper;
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

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LostAndFoundItemServiceTest {

    @Mock
    private LostAndFoundItemRepository itemRepository;
    @Mock
    private ClaimRepository claimRepository;
    @Mock
    private UserVerificationPort userVerification;
    @Mock
    private CurrentUserProvider currentUserProvider;
    @Mock
    private LostFoundEventPublisher eventPublisher;

    private LostAndFoundItemService service;

    @BeforeEach
    void setUp() {
        service = new LostAndFoundItemService(itemRepository, claimRepository, userVerification,
                currentUserProvider, eventPublisher, new ItemMapper());
    }

    @Test
    void createInitializesItemAndPublishesEvent() {
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(7L, Set.of("STUDENT")));
        when(itemRepository.save(any())).thenAnswer(invocation -> {
            LostAndFoundItem item = invocation.getArgument(0);
            ReflectionTestUtils.setField(item, "id", 12L);
            return item;
        });
        CreateItemRequest request = new CreateItemRequest("Telephone", "Telephone noir", "Electronique",
                ItemType.FOUND, "Bibliotheque");

        ItemResponse response = service.create(request);

        assertEquals(12L, response.id());
        assertEquals(ItemStatus.OPEN, response.statut());
        assertEquals(7L, response.userId());
        assertEquals(LocalDate.now(), response.dateDeclaration());
        verify(userVerification).verifyUserExists(7L);
        verify(eventPublisher).publish(argThat(event -> event.eventType().equals("FoundItemReported")
                && event.objectId().equals(12L)));
    }

    @Test
    void updateRejectsANonOwner() {
        LostAndFoundItem item = item(1L);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(99L, Set.of("STUDENT")));
        UpdateItemRequest request = new UpdateItemRequest("Nouveau", "Description", "Divers",
                ItemType.LOST, "Hall");

        assertThrows(ForbiddenOperationException.class, () -> service.update(10L, request));
        verify(itemRepository, never()).save(any());
    }

    @Test
    void deletePreservesItemsWithClaims() {
        LostAndFoundItem item = item(1L);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(1L, Set.of("STUDENT")));
        when(claimRepository.existsByObjet_Id(10L)).thenReturn(true);

        assertThrows(BusinessConflictException.class, () -> service.delete(10L));
        verify(itemRepository, never()).delete(any(LostAndFoundItem.class));
    }

    @Test
    void updateRejectsTypeChangeWhenClaimsExist() {
        LostAndFoundItem item = item(1L);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(1L, Set.of("STUDENT")));
        when(claimRepository.existsByObjet_Id(10L)).thenReturn(true);
        UpdateItemRequest request = new UpdateItemRequest("Badge", "Description", "Divers",
                ItemType.LOST, "Hall");

        assertThrows(BusinessConflictException.class, () -> service.update(10L, request));
        verify(itemRepository, never()).save(any());
    }

    @Test
    void adminCanDeleteAnItemOwnedBySomeoneElse() {
        LostAndFoundItem item = item(1L);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(currentUserProvider.getCurrentUser()).thenReturn(new CurrentUser(99L, Set.of("ADMIN")));
        when(claimRepository.existsByObjet_Id(10L)).thenReturn(false);

        service.delete(10L);

        verify(itemRepository).delete(item);
    }

    private LostAndFoundItem item(Long ownerId) {
        LostAndFoundItem item = new LostAndFoundItem("Badge", "Badge etudiant", "Papeterie",
                ItemType.FOUND, "Hall", ownerId);
        ReflectionTestUtils.setField(item, "id", 10L);
        return item;
    }
}
