package com.campusflow.lostfound.service;

import com.campusflow.lostfound.dto.CreateItemRequest;
import com.campusflow.lostfound.dto.ItemResponse;
import com.campusflow.lostfound.dto.UpdateItemRequest;
import com.campusflow.lostfound.entity.ItemStatus;
import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.entity.LostAndFoundItem;
import com.campusflow.lostfound.exception.BusinessConflictException;
import com.campusflow.lostfound.exception.ForbiddenOperationException;
import com.campusflow.lostfound.exception.ResourceNotFoundException;
import com.campusflow.lostfound.integration.event.LostFoundEvent;
import com.campusflow.lostfound.integration.event.LostFoundEventPublisher;
import com.campusflow.lostfound.integration.user.UserVerificationPort;
import com.campusflow.lostfound.mapper.ItemMapper;
import com.campusflow.lostfound.repository.ClaimRepository;
import com.campusflow.lostfound.repository.LostAndFoundItemRepository;
import com.campusflow.lostfound.security.CurrentUser;
import com.campusflow.lostfound.security.CurrentUserProvider;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class LostAndFoundItemService {

    private final LostAndFoundItemRepository itemRepository;
    private final ClaimRepository claimRepository;
    private final UserVerificationPort userVerification;
    private final CurrentUserProvider currentUserProvider;
    private final LostFoundEventPublisher eventPublisher;
    private final ItemMapper itemMapper;

    public LostAndFoundItemService(LostAndFoundItemRepository itemRepository,
                                   ClaimRepository claimRepository,
                                   UserVerificationPort userVerification,
                                   CurrentUserProvider currentUserProvider,
                                   LostFoundEventPublisher eventPublisher,
                                   ItemMapper itemMapper) {
        this.itemRepository = itemRepository;
        this.claimRepository = claimRepository;
        this.userVerification = userVerification;
        this.currentUserProvider = currentUserProvider;
        this.eventPublisher = eventPublisher;
        this.itemMapper = itemMapper;
    }

    @Transactional
    public ItemResponse create(CreateItemRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        userVerification.verifyUserExists(currentUser.userId());
        LostAndFoundItem item = new LostAndFoundItem(request.titre(), request.description(),
                request.categorie(), request.type(), request.lieu(), currentUser.userId());
        LostAndFoundItem saved = itemRepository.save(item);
        eventPublisher.publish(LostFoundEvent.itemReported(saved));
        return itemMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ItemResponse getById(Long id) {
        return itemMapper.toResponse(findItem(id));
    }

    @Transactional(readOnly = true)
    public Page<ItemResponse> search(ItemType type, ItemStatus statut, String categorie, String lieu,
                                     String q, Long userId, Pageable pageable) {
        Specification<LostAndFoundItem> specification = buildSpecification(type, statut, categorie, lieu, q, userId);
        return itemRepository.findAll(specification, pageable).map(itemMapper::toResponse);
    }

    @Transactional
    public ItemResponse update(Long id, UpdateItemRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        LostAndFoundItem item = findItem(id);
        assertOwnerOrAdmin(item, currentUser);
        if (item.getType() != request.type() && claimRepository.existsByObjet_Id(id)) {
            throw new BusinessConflictException("Impossible de changer le type d'une annonce ayant des reclamations");
        }
        item.update(request.titre(), request.description(), request.categorie(), request.type(), request.lieu());
        return itemMapper.toResponse(itemRepository.save(item));
    }

    @Transactional
    public void delete(Long id) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        LostAndFoundItem item = findItem(id);
        assertOwnerOrAdmin(item, currentUser);
        if (claimRepository.existsByObjet_Id(id)) {
            throw new BusinessConflictException("Impossible de supprimer une annonce ayant des reclamations");
        }
        itemRepository.delete(item);
    }

    private LostAndFoundItem findItem(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable : " + id));
    }

    private void assertOwnerOrAdmin(LostAndFoundItem item, CurrentUser currentUser) {
        if (!currentUser.isAdmin() && !item.getUserId().equals(currentUser.userId())) {
            throw new ForbiddenOperationException("Vous n'etes pas autorise a modifier cette annonce");
        }
    }

    private Specification<LostAndFoundItem> buildSpecification(ItemType type, ItemStatus statut,
                                                                String categorie, String lieu,
                                                                String q, Long userId) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (type != null) {
                predicates.add(criteriaBuilder.equal(root.get("type"), type));
            }
            if (statut != null) {
                predicates.add(criteriaBuilder.equal(root.get("statut"), statut));
            }
            if (categorie != null && !categorie.isBlank()) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("categorie")),
                        categorie.trim().toLowerCase(Locale.ROOT)));
            }
            if (lieu != null && !lieu.isBlank()) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("lieu")),
                        contains(lieu)));
            }
            if (q != null && !q.isBlank()) {
                String pattern = contains(q);
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("titre")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("lieu")), pattern)));
            }
            if (userId != null) {
                predicates.add(criteriaBuilder.equal(root.get("userId"), userId));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String contains(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
