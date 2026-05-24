package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class AttendanceResponse {
    private Long id;
    private String studentCode;
    private String studentName;
    private String className;
    private LocalDate attendanceDate;
    private LocalTime attendanceTime;
    private String status;
    private Double recognitionScore;
    private String markedBy;
}