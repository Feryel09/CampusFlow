package tn.esprit.campusflow.clubservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusflow.clubservice.client.UserServiceClient;
import tn.esprit.campusflow.clubservice.entity.*;
import tn.esprit.campusflow.clubservice.dto.ClubStatistics;
import tn.esprit.campusflow.clubservice.event.ClubEventPublisher;
import tn.esprit.campusflow.clubservice.exception.ConflictException;
import tn.esprit.campusflow.clubservice.exception.ResourceNotFoundException;
import tn.esprit.campusflow.clubservice.repository.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ClubService {
    private final ClubRepository clubRepository;
    private final ClubMembershipRepository membershipRepository;
    private final ClubActivityRepository activityRepository;
    private final ActivityParticipationRepository participationRepository;
    private final UserServiceClient userServiceClient;
    private final ClubEventPublisher eventPublisher;

    public ClubService(ClubRepository clubRepository,
                       ClubMembershipRepository membershipRepository,
                       ClubActivityRepository activityRepository,
                       ActivityParticipationRepository participationRepository,
                       UserServiceClient userServiceClient,
                       ClubEventPublisher eventPublisher) {
        this.clubRepository = clubRepository;
        this.membershipRepository = membershipRepository;
        this.activityRepository = activityRepository;
        this.participationRepository = participationRepository;
        this.userServiceClient = userServiceClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<Club> getAllClubs() { return clubRepository.findAll(); }

    @Transactional(readOnly = true)
    public Club getClub(Long id) { return findClub(id); }

    public Club createClub(Club club) {
        userServiceClient.verifyUserExists(club.getPresidentId());
        if (clubRepository.existsByNameIgnoreCase(club.getName())) {
            throw new ConflictException("Un club avec ce nom existe déjà");
        }
        club.setId(null);
        return clubRepository.save(club);
    }

    public Club updateClub(Long id, Club input) {
        Club club = findClub(id);
        if (!club.getPresidentId().equals(input.getPresidentId())) {
            userServiceClient.verifyUserExists(input.getPresidentId());
        }
        club.setName(input.getName());
        club.setDescription(input.getDescription());
        club.setPresidentId(input.getPresidentId());
        if (input.getStatus() != null) club.setStatus(input.getStatus());
        return clubRepository.save(club);
    }

    public void deleteClub(Long id) {
        Club club = findClub(id);
        List<ClubActivity> activities = activityRepository.findByClubId(id);
        for (ClubActivity activity : activities) {
            participationRepository.deleteAll(participationRepository.findByActivityId(activity.getId()));
        }
        activityRepository.deleteAll(activities);
        membershipRepository.deleteAll(membershipRepository.findByClubId(id));
        clubRepository.delete(club);
    }

    public List<ClubMembership> getMemberships(Long clubId) {
        findClub(clubId);
        return membershipRepository.findByClubId(clubId);
    }

    public ClubMembership requestMembership(Long clubId, Long studentId) {
        Club club = findClub(clubId);
        userServiceClient.verifyUserExists(studentId);
        if (membershipRepository.existsByClubIdAndStudentId(clubId, studentId)) {
            throw new ConflictException("Une demande ou adhésion existe déjà pour cet étudiant");
        }
        ClubMembership membership = new ClubMembership();
        membership.setClub(club);
        membership.setStudentId(studentId);
        membership.setStatus(MembershipStatus.PENDING);
        ClubMembership saved = membershipRepository.save(membership);

        Map<String, Object> event = new LinkedHashMap<>();
        event.put("membershipId", saved.getId());
        event.put("clubId", clubId);
        event.put("studentId", studentId);
        event.put("presidentId", club.getPresidentId());
        eventPublisher.publish("MembershipRequested", event);
        return saved;
    }

    public ClubMembership acceptMembership(Long id) {
        ClubMembership membership = findMembership(id);
        membership.setStatus(MembershipStatus.ACCEPTED);
        ClubMembership saved = membershipRepository.save(membership);

        Map<String, Object> event = new LinkedHashMap<>();
        event.put("membershipId", id);
        event.put("clubId", membership.getClub().getId());
        event.put("studentId", membership.getStudentId());
        event.put("presidentId", membership.getClub().getPresidentId());
        eventPublisher.publish("MembershipAccepted", event);
        return saved;
    }

    public ClubMembership rejectMembership(Long id) {
        ClubMembership membership = findMembership(id);
        membership.setStatus(MembershipStatus.REJECTED);
        return membershipRepository.save(membership);
    }

    public ClubMembership cancelMembership(Long id) {
        ClubMembership membership = findMembership(id);
        membership.setStatus(MembershipStatus.CANCELLED);
        return membershipRepository.save(membership);
    }


    public ClubMembership assignRole(Long membershipId, ClubMemberRole role) {
        ClubMembership membership = findMembership(membershipId);
        if (membership.getStatus() != MembershipStatus.ACCEPTED)
            throw new ConflictException("Seuls les membres acceptés peuvent recevoir un rôle");
        if (role == null) throw new ConflictException("Le rôle est obligatoire");
        membership.setRole(role);
        return membershipRepository.save(membership);
    }

    @Transactional(readOnly = true)
    public List<ClubMembership> getAllMemberships() { return membershipRepository.findAll(); }

    public ActivityParticipation registerForActivity(Long activityId, Long studentId) {
        ClubActivity activity = activityRepository.findById(activityId)
            .orElseThrow(() -> new ResourceNotFoundException("Activité " + activityId + " introuvable"));
        userServiceClient.verifyUserExists(studentId);
        if (participationRepository.existsByActivityIdAndStudentId(activityId, studentId))
            throw new ConflictException("Cet étudiant est déjà inscrit à cette activité");
        ActivityParticipation participation = new ActivityParticipation();
        participation.setActivity(activity);
        participation.setStudentId(studentId);
        return participationRepository.save(participation);
    }

    @Transactional(readOnly = true)
    public List<ActivityParticipation> getActivityParticipants(Long activityId) {
        if (!activityRepository.existsById(activityId))
            throw new ResourceNotFoundException("Activité " + activityId + " introuvable");
        return participationRepository.findByActivityId(activityId);
    }

    public ActivityParticipation updateParticipationStatus(Long participationId, ParticipationStatus status) {
        ActivityParticipation participation = participationRepository.findById(participationId)
            .orElseThrow(() -> new ResourceNotFoundException("Participation " + participationId + " introuvable"));
        if (status == null) throw new ConflictException("Le statut est obligatoire");
        participation.setStatus(status);
        return participationRepository.save(participation);
    }

    @Transactional(readOnly = true)
    public ClubStatistics getStatistics(Long clubId) {
        Club club = findClub(clubId);
        List<ClubMembership> memberships = membershipRepository.findByClubId(clubId);
        List<ClubActivity> activities = activityRepository.findByClubId(clubId);
        long accepted = memberships.stream().filter(m -> m.getStatus() == MembershipStatus.ACCEPTED).count();
        long pending = memberships.stream().filter(m -> m.getStatus() == MembershipStatus.PENDING).count();
        long registrations = participationRepository.countByActivityClubId(clubId);
        long attended = participationRepository.countByActivityClubIdAndStatus(clubId, ParticipationStatus.ATTENDED);
        return new ClubStatistics(clubId, club.getName(), memberships.size(), accepted, pending,
                activities.size(), registrations, attended);
    }

    @Transactional(readOnly = true)
    public List<ClubActivity> getActivities(Long clubId) {
        findClub(clubId);
        return activityRepository.findByClubId(clubId);
    }

    public ClubActivity createActivity(Long clubId, ClubActivity activity) {
        Club club = findClub(clubId);
        activity.setId(null);
        activity.setClub(club);
        ClubActivity saved = activityRepository.save(activity);

        Map<String, Object> event = new LinkedHashMap<>();
        event.put("activityId", saved.getId());
        event.put("clubId", clubId);
        event.put("title", saved.getTitle());
        event.put("activityDateTime", saved.getActivityDateTime().toString());
        event.put("location", saved.getLocation());
        event.put("presidentId", club.getPresidentId());
        eventPublisher.publish("ActivityCreated", event);
        return saved;
    }

    private Club findClub(Long id) {
        return clubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Club " + id + " introuvable"));
    }

    private ClubMembership findMembership(Long id) {
        return membershipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Adhésion " + id + " introuvable"));
    }
}
