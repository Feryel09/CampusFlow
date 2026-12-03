package com.campusflow.lostfound.integration;

import com.campusflow.lostfound.entity.ItemType;
import com.campusflow.lostfound.entity.LostAndFoundItem;
import com.campusflow.lostfound.integration.event.LostFoundEventPublisher;
import com.campusflow.lostfound.repository.ClaimRepository;
import com.campusflow.lostfound.repository.LostAndFoundItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private LostAndFoundItemRepository itemRepository;
    @Autowired
    private ClaimRepository claimRepository;

    @MockBean
    private LostFoundEventPublisher eventPublisher;

    @BeforeEach
    void cleanDatabase() {
        claimRepository.deleteAll();
        itemRepository.deleteAll();
    }

    @Test
    void creationRequiresAnIdentity() throws Exception {
        mockMvc.perform(post("/lost-found/objects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validItemBody()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyOwnerOrAdminCanUpdate() throws Exception {
        LostAndFoundItem item = itemRepository.save(new LostAndFoundItem("Badge", "Description",
                "Divers", ItemType.FOUND, "Hall", 1L));

        mockMvc.perform(put("/lost-found/objects/{id}", item.getId())
                        .header("X-User-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validItemBody()))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/lost-found/objects/{id}", item.getId())
                        .header("X-User-Id", "99")
                        .header("X-User-Roles", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validItemBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1));
    }

    private String validItemBody() {
        return """
                {"titre":"Badge","description":"Description","categorie":"Divers",
                "type":"FOUND","lieu":"Hall"}
                """;
    }
}
