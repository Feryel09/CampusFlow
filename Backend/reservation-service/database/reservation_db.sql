-- Optional MySQL setup. Hibernate can also create the schema at startup.
CREATE DATABASE IF NOT EXISTS reservation_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE reservation_db;

CREATE TABLE IF NOT EXISTS rooms (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    building VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,
    room_type VARCHAR(60) NOT NULL,
    status ENUM('AVAILABLE', 'UNAVAILABLE') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    start_date_time DATETIME(6) NOT NULL,
    end_date_time DATETIME(6) NOT NULL,
    purpose VARCHAR(500) NOT NULL,
    status ENUM('CANCELLED', 'CONFIRMED', 'PENDING', 'REJECTED') NOT NULL,
    CONSTRAINT fk_reservations_room FOREIGN KEY (room_id) REFERENCES rooms (id),
    INDEX idx_reservations_room_slot (room_id, status, start_date_time, end_date_time)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservation_event_outbox (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(36) NOT NULL,
    routing_key VARCHAR(40) NOT NULL,
    payload VARCHAR(2000) NOT NULL,
    CONSTRAINT uk_reservation_event_id UNIQUE (event_id)
) ENGINE=InnoDB;
