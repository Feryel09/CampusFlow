package com.campusflow.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.campusflow.event.client.UserClient;
import com.campusflow.event.messaging.EventMessagePublisher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs against in-memory H2 (see src/test/resources/application.properties): no MySQL, no Eureka needed. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EventApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private UserClient userClient;

    @MockitoBean
    private EventMessagePublisher messagePublisher;

    // ---------- helpers ----------

    private long postId(String url, String body) throws Exception {
        String json = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }

    private long category(String name) throws Exception {
        return postId("/event-categories", "{\"name\":\"" + name + "\",\"description\":\"desc\"}");
    }

    private String eventJson(String title, int capacity, long categoryId) {
        return """
                {"title":"%s","description":"d","location":"Amphi A",
                 "startDate":"2030-12-10T14:00:00","endDate":"2030-12-10T17:00:00",
                 "capacity":%d,"organizerId":1,"categoryId":%d}
                """.formatted(title, capacity, categoryId);
    }

    private long event(String title, int capacity, long categoryId) throws Exception {
        return postId("/events", eventJson(title, capacity, categoryId));
    }

    private long publishedEvent(String title, int capacity, long categoryId) throws Exception {
        long id = event(title, capacity, categoryId);
        mvc.perform(put("/events/" + id + "/publish")).andExpect(status().isOk());
        return id;
    }

    private long register(long eventId, long studentId) throws Exception {
        return postId("/events/" + eventId + "/registrations", "{\"studentId\":" + studentId + "}");
    }

    private void registerExpecting(long eventId, long studentId, int httpStatus) throws Exception {
        mvc.perform(post("/events/" + eventId + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + studentId + "}"))
                .andExpect(status().is(httpStatus));
    }

    // ---------- tests ----------

    @Test
    void newEventIsDraftThenPublished() throws Exception {
        long cat = category("Workshop");
        long id = event("Spring Workshop", 30, cat);

        mvc.perform(get("/events/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Spring Workshop"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.capacity").value(30))
                .andExpect(jsonPath("$.registeredCount").value(0))
                .andExpect(jsonPath("$.availableSeats").value(30))
                .andExpect(jsonPath("$.category.id").value(cat));

        mvc.perform(put("/events/" + id + "/publish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        mvc.perform(put("/events/" + id + "/publish")).andExpect(status().isConflict());
    }

    @Test
    void registrationFlowWithCapacity() throws Exception {
        long cat = category("Workshop");
        long draft = event("Draft", 2, cat);
        registerExpecting(draft, 10, 409); // not published yet

        long id = publishedEvent("Small event", 2, cat);
        long reg10 = register(id, 10);
        registerExpecting(id, 10, 409); // already registered
        register(id, 11);
        registerExpecting(id, 12, 409); // full

        mvc.perform(get("/events/" + id + "/registrations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].studentId").value(10))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));

        mvc.perform(get("/events/" + id))
                .andExpect(jsonPath("$.registeredCount").value(2))
                .andExpect(jsonPath("$.availableSeats").value(0));

        mvc.perform(delete("/registrations/" + reg10)).andExpect(status().isNoContent());
        mvc.perform(get("/events/" + id)).andExpect(jsonPath("$.availableSeats").value(1));
        mvc.perform(delete("/registrations/" + reg10)).andExpect(status().isNotFound());
        register(id, 12); // the freed seat can be taken
    }

    @Test
    void cancellingAnEventCancelsItsRegistrations() throws Exception {
        long cat = category("Sport");
        long id = publishedEvent("Tournament", 10, cat);
        register(id, 10);

        mvc.perform(put("/events/" + id + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.registeredCount").value(0));

        mvc.perform(get("/events/" + id + "/registrations"))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"));

        registerExpecting(id, 11, 409);
        mvc.perform(put("/events/" + id + "/cancel")).andExpect(status().isConflict());
        mvc.perform(put("/events/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("New title", 10, cat)))
                .andExpect(status().isConflict());
    }

    @Test
    void filterEventsByStatusAndCategory() throws Exception {
        long a = category("A");
        long b = category("B");
        publishedEvent("E1", 10, a);
        event("E2", 10, a);
        event("E3", 10, b);

        mvc.perform(get("/events")).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/events?status=PUBLISHED")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/events?status=DRAFT")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/events?categoryId=" + a)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/events?status=DRAFT&categoryId=" + a)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/event-categories/" + b + "/events")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void updateEvent() throws Exception {
        long cat = category("A");
        long other = category("B");
        long id = publishedEvent("Old", 5, cat);
        register(id, 10);
        register(id, 11);

        // capacity lower than the 2 confirmed registrations
        mvc.perform(put("/events/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("Old", 1, cat)))
                .andExpect(status().isConflict());

        mvc.perform(put("/events/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson("New title", 20, other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"))
                .andExpect(jsonPath("$.capacity").value(20))
                .andExpect(jsonPath("$.availableSeats").value(18))
                .andExpect(jsonPath("$.category.id").value(other))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void validationAndNotFound() throws Exception {
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.location").exists())
                .andExpect(jsonPath("$.errors.startDate").exists())
                .andExpect(jsonPath("$.errors.endDate").exists())
                .andExpect(jsonPath("$.errors.capacity").exists())
                .andExpect(jsonPath("$.errors.organizerId").exists())
                .andExpect(jsonPath("$.errors.categoryId").exists());

        // unknown category
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(eventJson("X", 5, 999)))
                .andExpect(status().isNotFound());

        // endDate before startDate
        long cat = category("A");
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"X","location":"Amphi","startDate":"2030-12-10T17:00:00",
                         "endDate":"2030-12-10T14:00:00","capacity":5,"organizerId":1,"categoryId":%d}
                        """.formatted(cat)))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/events/1/registrations").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/events/999")).andExpect(status().isNotFound());
        mvc.perform(get("/events/999/registrations")).andExpect(status().isNotFound());
        mvc.perform(post("/events/999/registrations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":1}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/events/999")).andExpect(status().isNotFound());
        mvc.perform(get("/event-categories/999")).andExpect(status().isNotFound());
        mvc.perform(get("/events?status=UNKNOWN")).andExpect(status().isBadRequest());
    }

    @Test
    void deleteEventRules() throws Exception {
        long cat = category("A");
        long id = publishedEvent("E", 5, cat);
        register(id, 10);

        mvc.perform(delete("/events/" + id)).andExpect(status().isConflict()); // confirmed registration
        mvc.perform(put("/events/" + id + "/cancel")).andExpect(status().isOk());
        mvc.perform(delete("/events/" + id)).andExpect(status().isNoContent()); // registrations are removed too
        mvc.perform(get("/events/" + id)).andExpect(status().isNotFound());

        long draft = event("Draft", 5, cat);
        mvc.perform(delete("/events/" + draft)).andExpect(status().isNoContent());
    }

    @Test
    void categoryRules() throws Exception {
        long cat = category("Dev");
        mvc.perform(post("/event-categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"dev\"}"))
                .andExpect(status().isConflict()); // duplicate name, case insensitive

        long id = event("E", 5, cat);
        mvc.perform(delete("/event-categories/" + cat)).andExpect(status().isConflict()); // still has events
        mvc.perform(delete("/events/" + id)).andExpect(status().isNoContent());
        mvc.perform(delete("/event-categories/" + cat)).andExpect(status().isNoContent());
    }

    @Test
    void swaggerDocsAreExposed() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Event Microservice API"))
                .andExpect(jsonPath("$.paths['/events']").exists())
                .andExpect(jsonPath("$.paths['/events/{eventId}/registrations']").exists())
                .andExpect(jsonPath("$.paths['/registrations/{id}']").exists())
                .andExpect(jsonPath("$.paths['/event-categories/{id}/events']").exists());
    }
}
