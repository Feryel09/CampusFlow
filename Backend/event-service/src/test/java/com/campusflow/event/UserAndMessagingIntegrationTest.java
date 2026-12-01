package com.campusflow.event;

import com.campusflow.event.client.UserClient;
import com.campusflow.event.client.UserResponse;
import com.campusflow.event.messaging.EventCancelledMessage;
import com.campusflow.event.messaging.EventMessagePublisher;
import com.campusflow.event.messaging.EventPublishedMessage;
import com.campusflow.event.messaging.RegistrationConfirmedMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "event.user-service.verification-enabled=true")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class UserAndMessagingIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private Jackson2JsonMessageConverter messageConverter;

    @MockitoBean
    private UserClient userClient;

    @MockitoBean
    private EventMessagePublisher messagePublisher;

    @BeforeEach
    void userExistsByDefault() {
        when(userClient.getUser(anyLong())).thenAnswer(invocation -> new UserResponse(invocation.getArgument(0)));
    }

    @Test
    void unknownOrganizerReturnsNotFound() throws Exception {
        doThrow(feignFailure(404)).when(userClient).getUser(1L);
        long categoryId = createCategory();

        createEvent(categoryId).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("User 1 not found"));
    }

    @Test
    void unavailableUserServiceReturns503() throws Exception {
        doThrow(feignFailure(503)).when(userClient).getUser(1L);
        long categoryId = createCategory();

        createEvent(categoryId).andExpect(status().isServiceUnavailable());
    }

    @Test
    void existingOrganizerCanCreateEvent() throws Exception {
        long categoryId = createCategory();
        createEvent(categoryId).andExpect(status().isCreated());
        verify(userClient).getUser(1L);
    }

    @Test
    void publishingEventSendsPublishedMessage() throws Exception {
        createAndPublishEvent();

        verify(messagePublisher).publishEventPublished(org.mockito.ArgumentMatchers.any(EventPublishedMessage.class));
    }

    @Test
    void cancellingEventSendsCancelledStudentIds() throws Exception {
        long eventId = createAndPublishEvent();
        mvc.perform(post("/events/" + eventId + "/registrations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/events/" + eventId + "/registrations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":11}"))
                .andExpect(status().isCreated());

        mvc.perform(put("/events/" + eventId + "/cancel")).andExpect(status().isOk());

        org.mockito.ArgumentCaptor<EventCancelledMessage> captor =
                org.mockito.ArgumentCaptor.forClass(EventCancelledMessage.class);
        verify(messagePublisher).publishEventCancelled(captor.capture());
        assertThat(captor.getValue().studentIds()).containsExactlyInAnyOrder(10L, 11L);
    }

    @Test
    void registrationSendsConfirmedMessage() throws Exception {
        long eventId = createAndPublishEvent();
        mvc.perform(post("/events/" + eventId + "/registrations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":10}"))
                .andExpect(status().isCreated());

        verify(messagePublisher).publishRegistrationConfirmed(
                org.mockito.ArgumentMatchers.any(RegistrationConfirmedMessage.class));
    }

    @Test
    void messagesSerializeDatesAsIso8601Strings() throws Exception {
        LocalDateTime startDate = LocalDateTime.of(2026, 12, 10, 14, 0);
        LocalDateTime registeredAt = LocalDateTime.of(2026, 12, 1, 9, 30);

        Message published = messageConverter.toMessage(new EventPublishedMessage(1L, "Test event", "Room A",
                startDate, startDate.plusHours(2), 2L, 3L), new MessageProperties());
        Message registration = messageConverter.toMessage(new RegistrationConfirmedMessage(4L, 1L,
                "Test event", 5L, registeredAt), new MessageProperties());

        JsonNode publishedJson = objectMapper.readTree(published.getBody());
        JsonNode registrationJson = objectMapper.readTree(registration.getBody());
        assertThat(publishedJson.get("startDate").isTextual()).isTrue();
        assertThat(publishedJson.get("startDate").asText()).isEqualTo("2026-12-10T14:00:00");
        assertThat(registrationJson.get("registeredAt").isTextual()).isTrue();
        assertThat(registrationJson.get("registeredAt").asText()).isEqualTo("2026-12-01T09:30:00");
    }

    private long createCategory() throws Exception {
        String result = mvc.perform(post("/event-categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test category\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new com.fasterxml.jackson.databind.ObjectMapper().readTree(result).get("id").asLong();
    }

    private org.springframework.test.web.servlet.ResultActions createEvent(long categoryId) throws Exception {
        return mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON)
                .content(eventJson(categoryId)));
    }

    private long createAndPublishEvent() throws Exception {
        long categoryId = createCategory();
        String result = createEvent(categoryId).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long eventId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(result).get("id").asLong();
        mvc.perform(put("/events/" + eventId + "/publish")).andExpect(status().isOk());
        return eventId;
    }

    private String eventJson(long categoryId) {
        return """
                {"title":"Test event","description":"desc","location":"Room A",
                 "startDate":"2030-12-10T14:00:00","endDate":"2030-12-10T17:00:00",
                 "capacity":10,"organizerId":1,"categoryId":%d}
                """.formatted(categoryId);
    }

    private FeignException feignFailure(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "http://user/api/users/1",
                Collections.emptyMap(), null, StandardCharsets.UTF_8, null);
        Response response = Response.builder().status(status).reason("failure").request(request).build();
        return FeignException.errorStatus("UserClient#getUser(Long)", response);
    }
}
