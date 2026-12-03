package com.campusflow.lostfound.mapper;

import com.campusflow.lostfound.dto.ItemResponse;
import com.campusflow.lostfound.entity.LostAndFoundItem;
import org.springframework.stereotype.Component;

@Component
public class ItemMapper {

    public ItemResponse toResponse(LostAndFoundItem item) {
        return new ItemResponse(item.getId(), item.getTitre(), item.getDescription(), item.getCategorie(),
                item.getType(), item.getLieu(), item.getDateDeclaration(), item.getStatut(), item.getUserId());
    }
}
