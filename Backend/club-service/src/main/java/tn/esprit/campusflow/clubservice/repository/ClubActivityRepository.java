package tn.esprit.campusflow.clubservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusflow.clubservice.entity.ClubActivity;

import java.util.List;

public interface ClubActivityRepository extends JpaRepository<ClubActivity, Long> {
    List<ClubActivity> findByClubId(Long clubId);
}
