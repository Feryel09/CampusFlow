package tn.esprit.campusflow.clubservice.dto;
public record ClubStatistics(Long clubId, String clubName, long totalMembers,
    long acceptedMembers, long pendingMemberships, long totalActivities,
    long totalRegistrations, long participantsAttended) {}
