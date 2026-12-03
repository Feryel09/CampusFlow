package com.campusflow.lostfound.controller;

import com.campusflow.lostfound.dto.ClaimResponse;
import com.campusflow.lostfound.entity.ClaimStatus;
import com.campusflow.lostfound.service.ClaimService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClaimController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("local")
class ClaimControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClaimService claimService;

    @Test
    void acceptsClaim() throws Exception {
        when(claimService.accept(5L)).thenReturn(response(ClaimStatus.ACCEPTED));

        mockMvc.perform(put("/lost-found/claims/5/accept"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTED"));
    }

    @Test
    void rejectsClaim() throws Exception {
        when(claimService.reject(5L)).thenReturn(response(ClaimStatus.REJECTED));

        mockMvc.perform(put("/lost-found/claims/5/reject"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("REJECTED"));
    }

    private ClaimResponse response(ClaimStatus status) {
        return new ClaimResponse(5L, 1L, 2L, "Message", LocalDateTime.now(), status);
    }
}
