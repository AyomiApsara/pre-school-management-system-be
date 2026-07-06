package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class TodayAppointmentDTO {
    private Long id;
    private String title;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private String requesterName;
    private String requesterRole;
    private String recipientName;
    private String recipientRole;
    private String status;
}
