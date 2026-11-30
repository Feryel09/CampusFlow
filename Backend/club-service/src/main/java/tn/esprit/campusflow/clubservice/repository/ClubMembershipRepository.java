package tn.esprit.campusflow.clubservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusflow.clubservice.entity.ClubMembership;

import java.util.List;

public interface ClubMembershipRepository extends JpaRepository<ClubMembership, Long> {
    boolean existsByClubIdAndStudentId(Long clubId, Long studentId);
    List<ClubMembership> findByClubId(Long clubId);
}
