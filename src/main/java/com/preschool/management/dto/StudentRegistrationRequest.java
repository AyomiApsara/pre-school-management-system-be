package com.preschool.management.dto;

import com.preschool.management.enums.Gender;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class StudentRegistrationRequest {
    private String academicYear;
    private String className;
    private String formNumber;
    private LocalDate admissionDate;

    private String fullName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String religion;
    private String address;
    private String bestContactNumber;

    private List<GuardianRequest> guardians;
    private List<EmergencyContactRequest> emergencyContacts;
    private MedicalInfoRequest medicalInfo;
}