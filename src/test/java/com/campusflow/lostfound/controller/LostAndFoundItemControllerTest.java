package com.campusflow.lostfound.controller;

import com.campusflow.lostfound.dto.CreateItemRequest;
import com.campusflow.lostfound.dto.ItemResponse;
import com.campusflow.lostfound.entity.ItemStatus;
import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.exception.ResourceNotFoundException;
import com.campusflow.lostfound.service.ClaimService;
import com.campusflow.lostfound.service.LostAndFoundItemService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LostAndFoundItemController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("local")
class LostAndFoundItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private LostAndFoundItemService itemService;
    @MockBean
    private ClaimService claimService;

    @Test
    void createsAnItem() throws Exception {
        when(itemService.create(any(CreateItemRequest.class))).thenReturn(sampleItem());
        String body = """
                {"titre":"Telephone","description":"Noir","categorie":"Electronique",
                "type":"FOUND","lieu":"Hall"}
                """;

        mockMvc.perform(post("/lost-found/objects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.statut").value("OPEN"));
    }

    @Test
    void rejectsInvalidItem() throws Exception {
        String body = """
                {"titre":"","description":"","categorie":"","type":null,"lieu":""}
                """;

        mockMvc.perform(post("/lost-found/objects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.titre").exists())
                .andExpect(jsonPath("$.fieldErrors.type").exists());
    }

    @Test
    void returnsNotFound() throws Exception {
        when(itemService.getById(99L)).thenThrow(new ResourceNotFoundException("Annonce introuvable : 99"));

        mockMvc.perform(get("/lost-found/objects/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Annonce introuvable : 99"));
    }

    @Test
    void searchesItems() throws Exception {
        when(itemService.search(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(sampleItem()), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/lost-found/objects").param("type", "FOUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].titre").value("Telephone"));
    }

    private ItemResponse sampleItem() {
        return new ItemResponse(1L, "Telephone", "Noir", "Electronique", ItemType.FOUND,
                "Hall", LocalDate.now(), ItemStatus.OPEN, 7L);
    }
}
