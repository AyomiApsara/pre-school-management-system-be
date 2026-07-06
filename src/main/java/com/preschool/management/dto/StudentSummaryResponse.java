package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StudentSummaryResponse {
    private Long id;
    private String studentCode;
    private String fullName;
    private String className;
    private String status;
}
