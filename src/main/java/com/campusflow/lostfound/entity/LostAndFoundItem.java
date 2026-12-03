package com.campusflow.lostfound.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "lost_found_items")
public class LostAndFoundItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 80)
    private String categorie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ItemType type;

    @Column(nullable = false, length = 150)
    private String lieu;

    @Column(name = "date_declaration", nullable = false)
    private LocalDate dateDeclaration;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ItemStatus statut;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    protected LostAndFoundItem() {
    }

    public LostAndFoundItem(String titre, String description, String categorie, ItemType type,
                            String lieu, Long userId) {
        this.titre = titre;
        this.description = description;
        this.categorie = categorie;
        this.type = type;
        this.lieu = lieu;
        this.userId = userId;
        this.dateDeclaration = LocalDate.now();
        this.statut = ItemStatus.OPEN;
    }

    public void update(String titre, String description, String categorie, ItemType type, String lieu) {
        this.titre = titre;
        this.description = description;
        this.categorie = categorie;
        this.type = type;
        this.lieu = lieu;
    }

    public void markClaimed() {
        this.statut = ItemStatus.CLAIMED;
    }

    public Long getId() {
        return id;
    }

    public String getTitre() {
        return titre;
    }

    public String getDescription() {
        return description;
    }

    public String getCategorie() {
        return categorie;
    }

    public ItemType getType() {
        return type;
    }

    public String getLieu() {
        return lieu;
    }

    public LocalDate getDateDeclaration() {
        return dateDeclaration;
    }

    public ItemStatus getStatut() {
        return statut;
    }

    public Long getUserId() {
        return userId;
    }
}
