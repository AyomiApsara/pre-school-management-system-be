package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ParentChildResponse {
    private String studentCode;
    private String fullName;
    private String className;
    private String profileImageUrl;
}