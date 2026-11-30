package tn.esprit.campusflow.clubservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusflow.clubservice.entity.ActivityParticipation;
import tn.esprit.campusflow.clubservice.entity.ParticipationStatus;
import java.util.List;

public interface ActivityParticipationRepository extends JpaRepository<ActivityParticipation, Long> {
    boolean existsByActivityIdAndStudentId(Long activityId, Long studentId);
    List<ActivityParticipation> findByActivityId(Long activityId);
    long countByActivityClubId(Long clubId);
    long countByActivityClubIdAndStatus(Long clubId, ParticipationStatus status);
}
