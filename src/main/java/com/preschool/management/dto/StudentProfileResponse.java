package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class StudentProfileResponse {
    private String studentCode;
    private String fullName;
    private String className;
    private String rollNo;
    private LocalDate dateOfBirth;
    private String gender;
    private String religion;
    private String address;
    private String profileImageUrl;
    private String fatherName;
    private String fatherPhone;
    private String fatherProfession;
    private String motherName;
    private String motherPhone;
    private String motherProfession;
    private String parentEmail;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactRelationship;
    private String medicalConditions;
    private String allergies;
    private String currentMedications;
    private String specialNotes;
    private String academicYear;
    private LocalDate admissionDate;
    private String status;
    private String classTeacherName;
}
