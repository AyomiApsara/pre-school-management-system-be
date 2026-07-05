package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmergencyProfileResponse {
    private boolean success;
    private String message;
    private String studentCode;
    private String studentName;
    private String className;
    private String parentName;
    private String parentPhone;
    private String parentEmail;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String medicalInfo;
    private String allergyInfo;
    private String address;
}
