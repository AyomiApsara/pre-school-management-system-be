package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ManualAttendanceRequest {
    private String studentCode;
    private LocalDate date;
    private String status;
}
