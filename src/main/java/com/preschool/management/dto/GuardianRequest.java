package com.preschool.management.dto;

import com.preschool.management.enums.GuardianType;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class GuardianRequest {
    private GuardianType guardianType;
    private String fullName;
    private String profession;
    private String religion;
    private LocalDate dateOfBirth;
    private String mobileNo;
    private String email;
}