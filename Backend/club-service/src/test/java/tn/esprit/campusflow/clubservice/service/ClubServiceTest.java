
package tn.esprit.campusflow.clubservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tn.esprit.campusflow.clubservice.client.UserServiceClient;
import tn.esprit.campusflow.clubservice.entity.Club;
import tn.esprit.campusflow.clubservice.event.ClubEventPublisher;
import tn.esprit.campusflow.clubservice.exception.ConflictException;
import tn.esprit.campusflow.clubservice.exception.ResourceNotFoundException;
import tn.esprit.campusflow.clubservice.repository.ClubActivityRepository;
import tn.esprit.campusflow.clubservice.repository.ClubMembershipRepository;
import tn.esprit.campusflow.clubservice.repository.ClubRepository;
import tn.esprit.campusflow.clubservice.repository.ActivityParticipationRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClubServiceTest {

    @Mock
    ClubRepository clubRepository;

    @Mock
    ClubMembershipRepository membershipRepository;

    @Mock
    ClubActivityRepository activityRepository;

    @Mock
    ActivityParticipationRepository participationRepository;

    @Mock
    UserServiceClient userServiceClient;

    @Mock
    ClubEventPublisher eventPublisher;

    private ClubService clubService;

    @BeforeEach
    void setUp() {
        clubService = new ClubService(
                clubRepository,
                membershipRepository,
                activityRepository,
                participationRepository,
                userServiceClient,
                eventPublisher
        );
    }

    @Test
    void getClubShouldThrowWhenClubDoesNotExist() {
        when(clubRepository.findById(42L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> clubService.getClub(42L)
        );
    }

    @Test
    void createClubShouldVerifyPresidentAndSave() {
        Club club = new Club();
        club.setName("Club Robotics");
        club.setPresidentId(7L);

        when(clubRepository.existsByNameIgnoreCase("Club Robotics"))
                .thenReturn(false);

        when(clubRepository.save(club))
                .thenReturn(club);

        Club result = clubService.createClub(club);

        verify(userServiceClient).verifyUserExists(7L);
        verify(clubRepository).save(club);

        assertEquals("Club Robotics", result.getName());
    }

    @Test
    void createClubShouldRejectDuplicateName() {
        Club club = new Club();
        club.setName("Robotics");
        club.setPresidentId(7L);

        when(clubRepository.existsByNameIgnoreCase("Robotics"))
                .thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> clubService.createClub(club)
        );

        verify(clubRepository, never()).save(any());
    }
}
