package tn.esprit.campusflow.clubservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusflow.clubservice.entity.Club;

public interface ClubRepository extends JpaRepository<Club, Long> {
    boolean existsByNameIgnoreCase(String name);
}
