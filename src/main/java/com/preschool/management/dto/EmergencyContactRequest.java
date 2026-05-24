package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmergencyContactRequest {
    private String fullName;
    private String mobileNo;
    private String nic;
    private String relationshipToChild;
}