package tn.esprit.campusflow.clubservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Table(name = "activity_participations",
       uniqueConstraints = @UniqueConstraint(columnNames = {"activity_id", "student_id"}))
public class ActivityParticipation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private ClubActivity activity;

    // Identifiant User Service : pas de relation JPA inter-microservices.
    @NotNull
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ParticipationStatus status = ParticipationStatus.REGISTERED;

    @Column(nullable = false)
    private LocalDateTime registeredAt;

    @PrePersist
    void onCreate() {
        if (status == null) status = ParticipationStatus.REGISTERED;
        if (registeredAt == null) registeredAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public ClubActivity getActivity() { return activity; }
    public void setActivity(ClubActivity activity) { this.activity = activity; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public ParticipationStatus getStatus() { return status; }
    public void setStatus(ParticipationStatus status) { this.status = status; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
}
