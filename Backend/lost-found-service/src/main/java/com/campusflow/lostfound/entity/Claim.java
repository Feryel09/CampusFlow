package com.campusflow.lostfound.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "objet_id", nullable = false)
    private LostAndFoundItem objet;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(name = "date_reclamation", nullable = false)
    private LocalDateTime dateReclamation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ClaimStatus statut;

    protected Claim() {
    }

    public Claim(LostAndFoundItem objet, Long userId, String message) {
        this.objet = objet;
        this.userId = userId;
        this.message = message;
        this.dateReclamation = LocalDateTime.now();
        this.statut = ClaimStatus.PENDING;
    }

    public void accept() {
        this.statut = ClaimStatus.ACCEPTED;
    }

    public void reject() {
        this.statut = ClaimStatus.REJECTED;
    }

    public Long getId() {
        return id;
    }

    public LostAndFoundItem getObjet() {
        return objet;
    }

    public Long getUserId() {
        return userId;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getDateReclamation() {
        return dateReclamation;
    }

    public ClaimStatus getStatut() {
        return statut;
    }
}
