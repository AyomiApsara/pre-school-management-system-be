package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TeacherResponseDTO {
    private Long id;
    private String teacherCode;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phone;
    private String qualification;
    private Long classRoomId;
    private String className;
    private String educationalDocumentPath;
    private String trainingLetterPath;
}
