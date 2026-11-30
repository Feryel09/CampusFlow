package tn.esprit.reservation.reservation.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.reservation.reservation.entity.PendingReservationEvent;
import tn.esprit.reservation.reservation.repository.PendingReservationEventRepository;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(name = "campusflow.events.publisher-enabled", havingValue = "true")
public class ReservationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ReservationEventPublisher.class);
    private static final int BATCH_SIZE = 25;

    private final PendingReservationEventRepository repository;
    private final RabbitTemplate rabbitTemplate;
    private final TransactionTemplate transactionTemplate;
    private final String exchange;

    public ReservationEventPublisher(PendingReservationEventRepository repository, RabbitTemplate rabbitTemplate,
                                     TransactionTemplate transactionTemplate,
                                     @Value("${campusflow.events.exchange}") String exchange) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
        this.transactionTemplate = transactionTemplate;
        this.exchange = exchange;
    }

    @Scheduled(fixedDelayString = "${campusflow.events.poll-delay}")
    public void publishPendingEvents() {
        try {
            for (int i = 0; i < BATCH_SIZE; i++) {
                Boolean sent = transactionTemplate.execute(transaction -> publishNext());
                if (!Boolean.TRUE.equals(sent)) {
                    return;
                }
            }
        } catch (RuntimeException ex) {
            log.warn("Reservation event delivery will be retried: {}", ex.getMessage());
        }
    }

    private boolean publishNext() {
        PendingReservationEvent event = repository.findFirstByOrderByIdAsc().orElse(null);
        if (event == null) {
            return false;
        }

        Message message = MessageBuilder.withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setMessageId(event.getEventId())
                .setType(event.getRoutingKey())
                .build();

        CorrelationData correlation = new CorrelationData();
        rabbitTemplate.send(exchange, event.getRoutingKey(), message, correlation);
        waitForConfirmation(correlation);
        repository.delete(event);
        return true;
    }

    private void waitForConfirmation(CorrelationData correlation) {
        try {
            CorrelationData.Confirm confirmation = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirmation.isAck() || correlation.getReturned() != null) {
                throw new IllegalStateException("RabbitMQ did not accept or route the reservation event");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for RabbitMQ confirmation", ex);
        } catch (ExecutionException | TimeoutException ex) {
            throw new IllegalStateException("RabbitMQ did not confirm the reservation event", ex);
        }
    }
}
