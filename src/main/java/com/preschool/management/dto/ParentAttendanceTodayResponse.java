package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ParentAttendanceTodayResponse {
    private boolean marked;
    private String status;
    private LocalDate date;
    private String markedTime;
    private String markedBy;
    private String message;
}