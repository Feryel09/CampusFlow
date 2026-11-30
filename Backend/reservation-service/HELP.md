# CampusFlow Reservation

This Spring Boot service manages rooms and reservations in a dedicated MySQL database. It follows the `condidat` project structure with controllers, DTOs, a mapper, services, JPA repositories, and shared HTTP error handling.

## Run locally

1. Start MySQL on port 3306. By default the service connects as `root` with an empty password and creates `reservation_db` when permitted. You can also import [database/reservation_db.sql](database/reservation_db.sql).
2. Start the supplied Eureka project on port 8777. To run standalone, set `EUREKA_ENABLED=false`.
3. Run `ReservationApplication` in IntelliJ or use the Maven wrapper with Java 17.

```powershell
.\mvnw.cmd spring-boot:run
```

Open [Swagger UI](http://localhost:8085/swagger-ui.html). The [health endpoint](http://localhost:8085/actuator/health) reports service status.

Set `RESERVATION_DB_URL`, `RESERVATION_DB_USER`, and `RESERVATION_DB_PASSWORD` to override the MySQL connection. Set `RESERVATION_PORT` or `EUREKA_URL` to override the service port or registry URL.

## API

| Method | Path | Result |
| --- | --- | --- |
| GET, POST | `/api/rooms` | List or create rooms |
| GET, PUT, DELETE | `/api/rooms/{id}` | Read, update or delete a room |
| GET | `/api/rooms/{id}/availability?startDateTime=...&endDateTime=...` | Check availability for the interval |
| GET, POST | `/api/reservations` | List or request reservations |
| GET | `/api/reservations/{id}` | Read a reservation |
| PUT | `/api/reservations/{id}/confirm` | Confirm a pending request |
| PUT | `/api/reservations/{id}/reject` | Reject a pending request |
| PUT | `/api/reservations/{id}/cancel` | Cancel a pending or confirmed reservation |

The same paths are available without the `/api` prefix. Send local date-times in ISO 8601 format, such as `2027-06-10T09:00:00`. Pending and confirmed reservations hold the slot. Adjacent slots are allowed. Unavailable rooms reject new requests, and rooms with reservation history cannot be deleted.

Example room request

```json
{"name":"A101","building":"Building A","capacity":30,"roomType":"Classroom"}
```

Example reservation request

```json
{"roomId":1,"userId":42,"startDateTime":"2027-06-10T09:00:00","endDateTime":"2027-06-10T10:00:00","purpose":"Club meeting"}
```

This standalone service accepts a caller-supplied `userId`. CampusFlow User Service verification and authorization are separate integration work.

## RabbitMQ

The service publishes JSON to the durable topic exchange `campusflow.events`. Create a durable queue for the Notification Service and bind it to all four routing keys.

| Routing key and event type | Trigger |
| --- | --- |
| `ReservationRequested` | A reservation is created |
| `ReservationConfirmed` | A pending reservation is confirmed |
| `ReservationRejected` | A pending reservation is rejected |
| `ReservationCancelled` | A reservation is cancelled |

Each message includes `eventId`, `eventType`, `occurredAt`, `producer` and a `data` object with `reservationId`, `userId` and `roomId`. Events are stored with the reservation change and retried until RabbitMQ confirms delivery to a queue. Consumers can deduplicate redelivery using `eventId`.

The defaults use RabbitMQ on `localhost:5672` with `guest` credentials. Set `RABBITMQ_URL` to an AMQP or AMQPS URL, or set `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER` and `RABBITMQ_PASSWORD`. Set `RESERVATION_EVENTS_EXCHANGE` to override the exchange name. Set `RESERVATION_EVENT_PUBLISHER_ENABLED=false` to pause delivery while retaining pending events.

## Tests

`.\mvnw.cmd test` runs API integration tests using in-memory H2 with Eureka disabled.
