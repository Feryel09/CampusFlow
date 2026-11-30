package tn.esprit.reservation;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.reservation.reservation.event.ReservationEventPublisher;
import tn.esprit.reservation.reservation.repository.PendingReservationEventRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ReservationApplicationTests {

    private static final String ROOM = """
            {"name":"A101","building":"Building A","capacity":30,"roomType":"Classroom"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private PendingReservationEventRepository outbox;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void roomManagementSupportsBothApiPaths() throws Exception {
        long roomId = createRoom();
        mvc.perform(get("/rooms/" + roomId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        mvc.perform(put("/api/rooms/" + roomId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"A102","building":"Building A","capacity":20,
                                 "roomType":"Classroom","status":"UNAVAILABLE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("A102"));
        availability(roomId, "09", "10").andExpect(jsonPath("$.available").value(false));
        requestReservation(roomId, "09", "10").andExpect(status().isConflict());

        mvc.perform(delete("/api/rooms/" + roomId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/rooms/" + roomId)).andExpect(status().isNotFound());
    }

    @Test
    void activeReservationsBlockOverlapsAndCancellationFreesTheSlot() throws Exception {
        long roomId = createRoom();
        availability(roomId, "09", "10").andExpect(jsonPath("$.available").value(true));

        long reservationId = idOf(requestReservation(roomId, "09", "10")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING")));
        availability(roomId, "09", "11").andExpect(jsonPath("$.available").value(false));
        requestReservation(roomId, "08", "10").andExpect(status().isConflict());
        requestReservation(roomId, "10", "11").andExpect(status().isCreated());
        mvc.perform(delete("/api/rooms/" + roomId)).andExpect(status().isConflict());

        String reservation = "/api/reservations/" + reservationId;
        mvc.perform(put(reservation + "/confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        requestReservation(roomId, "09", "10").andExpect(status().isConflict());
        mvc.perform(put(reservation + "/reject")).andExpect(status().isConflict());
        mvc.perform(put(reservation + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        availability(roomId, "09", "10").andExpect(jsonPath("$.available").value(true));
        requestReservation(roomId, "09", "10").andExpect(status().isCreated());
    }

    @Test
    void rejectionReleasesTheSlotAndInvalidIntervalsReturnBadRequest() throws Exception {
        long roomId = createRoom();
        requestReservation(roomId, "11", "10")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid time slot"));
        long reservationId = idOf(requestReservation(roomId, "09", "10").andExpect(status().isCreated()));
        mvc.perform(put("/reservations/" + reservationId + "/reject"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        availability(roomId, "09", "10").andExpect(jsonPath("$.available").value(true));
        mvc.perform(get("/api/reservations/" + reservationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(roomId));
    }

    @Test
    void concurrentRequestsForTheSameSlotCreateOnlyOneReservation() throws Exception {
        long roomId = createRoom();
        var workers = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try {
            Callable<Integer> bookRoom = () -> {
                ready.countDown();
                assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                return requestReservation(roomId, "09", "10").andReturn().getResponse().getStatus();
            };
            var first = workers.submit(bookRoom);
            var second = workers.submit(bookRoom);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        } finally {
            workers.shutdownNow();
        }
    }

    @Test
    void publishesCommittedReservationEventsAndRetriesWithTheSameId() throws Exception {
        outbox.deleteAll();
        long roomId = createRoom();
        long confirmed = idOf(requestReservation(roomId, "09", "10").andExpect(status().isCreated()));
        long rejected = idOf(requestReservation(roomId, "10", "11").andExpect(status().isCreated()));
        requestReservation(roomId, "09", "10").andExpect(status().isConflict());
        mvc.perform(put("/api/reservations/" + confirmed + "/confirm")).andExpect(status().isOk());
        mvc.perform(put("/api/reservations/" + rejected + "/reject")).andExpect(status().isOk());
        mvc.perform(put("/api/reservations/" + confirmed + "/cancel")).andExpect(status().isOk());
        assertThat(outbox.count()).isEqualTo(5);

        RabbitTemplate broker = mock(RabbitTemplate.class);
        List<Message> sent = new ArrayList<>();
        doAnswer(invocation -> {
            Message message = invocation.getArgument(2);
            sent.add(message);
            assertThat(invocation.<String>getArgument(1)).isEqualTo(message.getMessageProperties().getType());
            CorrelationData confirmation = invocation.getArgument(3);
            confirmation.getFuture().complete(new CorrelationData.Confirm(sent.size() > 1, null));
            return null;
        }).when(broker).send(eq("campusflow.events"), anyString(), any(Message.class), any(CorrelationData.class));
        var publisher = new ReservationEventPublisher(outbox, broker, transactionTemplate, "campusflow.events");

        publisher.publishPendingEvents();
        assertThat(outbox.count()).isEqualTo(5);

        publisher.publishPendingEvents();
        assertThat(outbox.count()).isZero();
        assertThat(sent).extracting(message -> message.getMessageProperties().getType())
                .containsExactly("ReservationRequested", "ReservationRequested", "ReservationRequested",
                        "ReservationConfirmed", "ReservationRejected", "ReservationCancelled");
        assertThat(sent.get(0).getMessageProperties().getMessageId())
                .isEqualTo(sent.get(1).getMessageProperties().getMessageId());

        var event = mapper.readTree(sent.get(3).getBody());
        assertThat(event.path("eventId").asText()).isEqualTo(sent.get(3).getMessageProperties().getMessageId());
        assertThat(event.path("eventType").asText()).isEqualTo("ReservationConfirmed");
        assertThat(event.path("producer").asText()).isEqualTo("reservation-service");
        assertThat(event.path("occurredAt").isTextual()).isTrue();
        assertThat(event.path("data").path("reservationId").asLong()).isEqualTo(confirmed);
        assertThat(event.path("data").path("userId").asLong()).isEqualTo(42L);
        assertThat(event.path("data").path("roomId").asLong()).isEqualTo(roomId);
    }

    private long createRoom() throws Exception {
        return idOf(mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(ROOM))
                .andExpect(status().isCreated()));
    }

    private long idOf(ResultActions request) throws Exception {
        return mapper.readTree(request.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    private ResultActions requestReservation(long roomId, String startHour, String endHour) throws Exception {
        String body = """
                {"roomId":%d,"userId":42,"startDateTime":"2027-06-10T%s:00:00",
                 "endDateTime":"2027-06-10T%s:00:00","purpose":"Club meeting"}
                """.formatted(roomId, startHour, endHour);
        return mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions availability(long roomId, String startHour, String endHour) throws Exception {
        return mvc.perform(get("/api/rooms/" + roomId + "/availability")
                        .param("startDateTime", "2027-06-10T" + startHour + ":00:00")
                        .param("endDateTime", "2027-06-10T" + endHour + ":00:00"))
                .andExpect(status().isOk());
    }
}
