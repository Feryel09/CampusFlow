package com.campusflow.user.entity;

import jakarta.persistence.*;

/** Informations universitaires d'un étudiant (one-to-one avec Profile). */
@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false, unique = true)
    private Profile profile;

    @Column(name = "student_number", nullable = false, unique = true, length = 30)
    private String studentNumber;

    @Column(nullable = false, length = 100)
    private String major;

    @Column(name = "study_level", nullable = false, length = 30)
    private String studyLevel;

    public StudentProfile() {
    }

    public StudentProfile(String studentNumber, String major, String studyLevel) {
        this.studentNumber = studentNumber;
        this.major = major;
        this.studyLevel = studyLevel;
    }

    public Long getId() { return id; }

    public Profile getProfile() { return profile; }
    public void setProfile(Profile profile) { this.profile = profile; }

    public String getStudentNumber() { return studentNumber; }
    public void setStudentNumber(String studentNumber) { this.studentNumber = studentNumber; }

    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }

    public String getStudyLevel() { return studyLevel; }
    public void setStudyLevel(String studyLevel) { this.studyLevel = studyLevel; }
}
