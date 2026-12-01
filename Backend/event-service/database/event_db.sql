-- =====================================================================
--  Event microservice (CampusFlow) - base MySQL  event_db
--  OPTIONNEL : l'application cree deja les tables (ddl-auto=update).
--  Ce script sert a repartir de zero avec des donnees de demonstration.
--  Lancer :  mysql -u root -p < event_db.sql   (ou phpMyAdmin > Importer)
--  ATTENTION : il supprime les tables existantes.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS event_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE event_db;

DROP TABLE IF EXISTS event_registrations;
DROP TABLE IF EXISTS events;
DROP TABLE IF EXISTS event_categories;

-- ---------------------------------------------------------------------
--  Table: event_categories
-- ---------------------------------------------------------------------
CREATE TABLE event_categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    CONSTRAINT pk_event_categories PRIMARY KEY (id),
    CONSTRAINT uk_event_category_name UNIQUE (name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Table: events   (many events -> one category)
--  organizer_id = id d'un utilisateur du User Service (pas de cle etrangere entre services)
-- ---------------------------------------------------------------------
CREATE TABLE events (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    title        VARCHAR(150)  NOT NULL,
    description  VARCHAR(2000) NULL,
    location     VARCHAR(200)  NOT NULL,
    start_date   DATETIME(6)   NOT NULL,
    end_date     DATETIME(6)   NOT NULL,
    capacity     INT           NOT NULL,
    status       VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    organizer_id BIGINT        NOT NULL,
    created_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    category_id  BIGINT        NOT NULL,
    CONSTRAINT pk_events PRIMARY KEY (id),
    CONSTRAINT fk_event_category FOREIGN KEY (category_id)
        REFERENCES event_categories (id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT ck_event_capacity CHECK (capacity > 0),
    CONSTRAINT ck_event_dates CHECK (end_date > start_date),
    CONSTRAINT ck_event_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED'))
) ENGINE = InnoDB;

CREATE INDEX idx_event_status ON events (status);
CREATE INDEX idx_event_start_date ON events (start_date);

-- ---------------------------------------------------------------------
--  Table: event_registrations   (many registrations -> one event)
--  student_id = id d'un utilisateur du User Service
-- ---------------------------------------------------------------------
CREATE TABLE event_registrations (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    event_id      BIGINT      NOT NULL,
    student_id    BIGINT      NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
    registered_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_event_registrations PRIMARY KEY (id),
    CONSTRAINT fk_registration_event FOREIGN KEY (event_id)
        REFERENCES events (id)
        ON DELETE CASCADE,
    CONSTRAINT uk_registration_event_student UNIQUE (event_id, student_id),
    CONSTRAINT ck_registration_status CHECK (status IN ('CONFIRMED', 'CANCELLED'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Sample data
-- ---------------------------------------------------------------------
INSERT INTO event_categories (name, description) VALUES
  ('Conference', 'Conferences et talks'),
  ('Workshop',   'Ateliers pratiques'),
  ('Sport',      'Tournois et activites sportives'),
  ('Culture',    'Concerts, theatre, expositions');

INSERT INTO events (title, description, location, start_date, end_date, capacity, status, organizer_id, category_id) VALUES
  ('Atelier Spring Boot',   'Construire un microservice pas a pas',      'Salle B12', '2026-12-10 14:00:00', '2026-12-10 17:00:00', 30,  'PUBLISHED', 1, 2),
  ('Conference IA',         'L''IA dans la vie universitaire',           'Amphi A',   '2026-12-15 10:00:00', '2026-12-15 12:00:00', 200, 'PUBLISHED', 1, 1),
  ('Tournoi de football',   'Tournoi inter-classes',                     'Stade',     '2026-12-20 09:00:00', '2026-12-20 18:00:00', 60,  'DRAFT',     2, 3),
  ('Soiree culturelle',     'Musique et theatre etudiant',               'Salle des fetes', '2026-12-05 19:00:00', '2026-12-05 22:00:00', 100, 'CANCELLED', 2, 4);

INSERT INTO event_registrations (event_id, student_id, status) VALUES
  (1, 10, 'CONFIRMED'),
  (1, 11, 'CONFIRMED'),
  (2, 10, 'CONFIRMED'),
  (4, 12, 'CANCELLED');
