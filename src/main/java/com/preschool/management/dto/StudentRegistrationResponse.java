package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StudentRegistrationResponse {
    private Long studentId;
    private String studentCode;
    private String parentUsername;
    private Boolean emailSent;
    private String emailStatusMessage;
    private String formNumber;
    private String fullName;
    private String academicYear;
    private String className;
    private String message;
    private boolean success;
}