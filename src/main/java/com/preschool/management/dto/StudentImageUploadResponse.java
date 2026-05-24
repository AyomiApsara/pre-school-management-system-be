package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StudentImageUploadResponse {
    private Long studentId;
    private String studentCode;
    private String frontImagePath;
    private String leftImagePath;
    private String rightImagePath;
    private String message;
    private boolean success;
}