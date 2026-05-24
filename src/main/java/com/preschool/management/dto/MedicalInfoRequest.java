package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MedicalInfoRequest {
    private Boolean longTermMedicine;
    private String longTermMedicineDetails;
    private Boolean hasAllergy;
    private String allergyDetails;
    private Boolean hasSpecialNeeds;
    private String specialNeedsDetails;
}