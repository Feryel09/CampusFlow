package com.campusflow.lostfound.integration;

import com.campusflow.lostfound.integration.event.LostFoundEvent;
import com.campusflow.lostfound.integration.event.LostFoundEventPublisher;
import com.campusflow.lostfound.repository.ClaimRepository;
import com.campusflow.lostfound.repository.LostAndFoundItemRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class LostFoundApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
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
    void completeFoundItemClaimWorkflow() throws Exception {
        long itemId = createItem("FOUND", "Telephone", 1L);
        String claimBody = "{\"message\":\"Je peux prouver qu'il est a moi\"}";

        MvcResult claimResult = mockMvc.perform(post("/lost-found/objects/{id}/claims", itemId)
                        .header("X-User-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PENDING"))
                .andReturn();
        long claimId = objectMapper.readTree(claimResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/lost-found/objects/{id}/claims", itemId)
                        .header("X-User-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/lost-found/claims/{id}/accept", claimId)
                        .header("X-User-Id", "2"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/lost-found/claims/{id}/accept", claimId)
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTED"));

        mockMvc.perform(get("/lost-found/objects/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("CLAIMED"));

        mockMvc.perform(put("/lost-found/claims/{id}/accept", claimId)
                        .header("X-User-Id", "1"))
                .andExpect(status().isConflict());

        ArgumentCaptor<LostFoundEvent> events = ArgumentCaptor.forClass(LostFoundEvent.class);
        verify(eventPublisher, times(2)).publish(events.capture());
        assertEquals(List.of("FoundItemReported", "ClaimSubmitted"),
                events.getAllValues().stream().map(LostFoundEvent::eventType).toList());
    }

    @Test
    void searchesAndDeletesLostItem() throws Exception {
        long itemId = createItem("LOST", "Carte etudiante", 1L);

        mockMvc.perform(get("/lost-found/objects")
                        .param("type", "LOST")
                        .param("q", "carte"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(itemId));

        mockMvc.perform(delete("/lost-found/objects/{id}", itemId)
                        .header("X-User-Id", "2"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/lost-found/objects/{id}", itemId)
                        .header("X-User-Id", "1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/lost-found/objects/{id}", itemId))
                .andExpect(status().isNotFound());
    }

    @Test
    void refusesSelfClaimAndClaimOnLostItem() throws Exception {
        long lostItemId = createItem("LOST", "Cles", 1L);
        long foundItemId = createItem("FOUND", "Lunettes", 1L);
        String body = "{\"message\":\"Message\"}";

        mockMvc.perform(post("/lost-found/objects/{id}/claims", lostItemId)
                        .header("X-User-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/lost-found/objects/{id}/claims", foundItemId)
                        .header("X-User-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    private long createItem(String type, String title, long userId) throws Exception {
        String body = """
                {"titre":"%s","description":"Description de %s","categorie":"Divers",
                "type":"%s","lieu":"Hall"}
                """.formatted(title, title, type);
        MvcResult result = mockMvc.perform(post("/lost-found/objects")
                        .header("X-User-Id", String.valueOf(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("id").asLong();
    }
}
