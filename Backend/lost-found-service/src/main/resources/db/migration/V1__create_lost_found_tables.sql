CREATE TABLE lost_found_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    titre VARCHAR(150) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    categorie VARCHAR(80) NOT NULL,
    type VARCHAR(10) NOT NULL,
    lieu VARCHAR(150) NOT NULL,
    date_declaration DATE NOT NULL,
    statut VARCHAR(10) NOT NULL,
    user_id BIGINT NOT NULL
);

CREATE INDEX idx_items_type_statut ON lost_found_items (type, statut);
CREATE INDEX idx_items_categorie ON lost_found_items (categorie);
CREATE INDEX idx_items_user_id ON lost_found_items (user_id);

CREATE TABLE claims (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    objet_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    message VARCHAR(2000) NOT NULL,
    date_reclamation TIMESTAMP(6) NOT NULL,
    statut VARCHAR(10) NOT NULL,
    CONSTRAINT fk_claims_object FOREIGN KEY (objet_id) REFERENCES lost_found_items (id)
);

CREATE INDEX idx_claims_objet_statut ON claims (objet_id, statut);
CREATE INDEX idx_claims_user_id ON claims (user_id);
