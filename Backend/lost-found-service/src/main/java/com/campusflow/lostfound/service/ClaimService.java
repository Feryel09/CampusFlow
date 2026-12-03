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
import com.campusflow.lostfound.exception.ResourceNotFoundException;
import com.campusflow.lostfound.integration.event.LostFoundEvent;
import com.campusflow.lostfound.integration.event.LostFoundEventPublisher;
import com.campusflow.lostfound.integration.user.UserVerificationPort;
import com.campusflow.lostfound.mapper.ClaimMapper;
import com.campusflow.lostfound.repository.ClaimRepository;
import com.campusflow.lostfound.repository.LostAndFoundItemRepository;
import com.campusflow.lostfound.security.CurrentUser;
import com.campusflow.lostfound.security.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final LostAndFoundItemRepository itemRepository;
    private final UserVerificationPort userVerification;
    private final CurrentUserProvider currentUserProvider;
    private final LostFoundEventPublisher eventPublisher;
    private final ClaimMapper claimMapper;

    public ClaimService(ClaimRepository claimRepository,
                        LostAndFoundItemRepository itemRepository,
                        UserVerificationPort userVerification,
                        CurrentUserProvider currentUserProvider,
                        LostFoundEventPublisher eventPublisher,
                        ClaimMapper claimMapper) {
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.userVerification = userVerification;
        this.currentUserProvider = currentUserProvider;
        this.eventPublisher = eventPublisher;
        this.claimMapper = claimMapper;
    }

    @Transactional
    public ClaimResponse create(Long itemId, CreateClaimRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        userVerification.verifyUserExists(currentUser.userId());
        LostAndFoundItem item = itemRepository.findByIdForUpdate(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable : " + itemId));
        if (item.getType() != ItemType.FOUND) {
            throw new BusinessConflictException("Seuls les objets trouves peuvent etre reclames");
        }
        if (item.getStatut() != ItemStatus.OPEN) {
            throw new BusinessConflictException("Cette annonce n'accepte plus de reclamations");
        }
        if (item.getUserId().equals(currentUser.userId())) {
            throw new BusinessConflictException("Le declarant ne peut pas reclamer sa propre annonce");
        }
        if (claimRepository.existsByObjet_IdAndUserIdAndStatut(
                itemId, currentUser.userId(), ClaimStatus.PENDING)) {
            throw new BusinessConflictException("Une reclamation est deja en attente pour cet objet");
        }
        Claim saved = claimRepository.save(new Claim(item, currentUser.userId(), request.message()));
        eventPublisher.publish(LostFoundEvent.claimSubmitted(saved));
        return claimMapper.toResponse(saved);
    }

    @Transactional
    public ClaimResponse accept(Long claimId) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        Claim claim = loadClaimWithLockedItem(claimId);
        assertOwnerOrAdmin(claim.getObjet(), currentUser);
        if (claim.getStatut() != ClaimStatus.PENDING) {
            throw new BusinessConflictException("Seule une reclamation en attente peut etre acceptee");
        }
        LostAndFoundItem item = claim.getObjet();
        if (item.getStatut() != ItemStatus.OPEN) {
            throw new BusinessConflictException("L'objet a deja ete attribue ou restitue");
        }
        claim.accept();
        item.markClaimed();
        List<Claim> otherPendingClaims = claimRepository.findByObjet_IdAndStatut(item.getId(), ClaimStatus.PENDING);
        otherPendingClaims.stream()
                .filter(other -> !other.getId().equals(claimId))
                .forEach(Claim::reject);
        return claimMapper.toResponse(claim);
    }

    @Transactional
    public ClaimResponse reject(Long claimId) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        Claim claim = loadClaimWithLockedItem(claimId);
        assertOwnerOrAdmin(claim.getObjet(), currentUser);
        if (claim.getStatut() != ClaimStatus.PENDING) {
            throw new BusinessConflictException("Seule une reclamation en attente peut etre refusee");
        }
        claim.reject();
        return claimMapper.toResponse(claim);
    }

    private Claim loadClaimWithLockedItem(Long claimId) {
        Long itemId = claimRepository.findObjectIdByClaimId(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Reclamation introuvable : " + claimId));
        itemRepository.findByIdForUpdate(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable : " + itemId));
        return claimRepository.findDetailedById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Reclamation introuvable : " + claimId));
    }

    private void assertOwnerOrAdmin(LostAndFoundItem item, CurrentUser currentUser) {
        if (!currentUser.isAdmin() && !item.getUserId().equals(currentUser.userId())) {
            throw new ForbiddenOperationException("Seul le declarant ou un administrateur peut traiter la reclamation");
        }
    }
}
