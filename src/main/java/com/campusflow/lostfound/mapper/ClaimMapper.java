package com.campusflow.lostfound.mapper;

import com.campusflow.lostfound.dto.ClaimResponse;
import com.campusflow.lostfound.entity.Claim;
import org.springframework.stereotype.Component;

@Component
public class ClaimMapper {

    public ClaimResponse toResponse(Claim claim) {
        return new ClaimResponse(claim.getId(), claim.getObjet().getId(), claim.getUserId(),
                claim.getMessage(), claim.getDateReclamation(), claim.getStatut());
    }
}
