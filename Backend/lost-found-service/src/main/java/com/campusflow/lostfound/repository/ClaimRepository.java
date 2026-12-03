package com.campusflow.lostfound.repository;

import com.campusflow.lostfound.entity.Claim;
import com.campusflow.lostfound.entity.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    boolean existsByObjet_IdAndUserIdAndStatut(Long objetId, Long userId, ClaimStatus statut);

    boolean existsByObjet_Id(Long objetId);

    List<Claim> findByObjet_IdAndStatut(Long objetId, ClaimStatus statut);

    @Query("select claim from Claim claim join fetch claim.objet where claim.id = :id")
    Optional<Claim> findDetailedById(@Param("id") Long id);

    @Query("select claim.objet.id from Claim claim where claim.id = :id")
    Optional<Long> findObjectIdByClaimId(@Param("id") Long id);
}
