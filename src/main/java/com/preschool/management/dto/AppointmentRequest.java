package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class AppointmentRequest {
    private String title;
    private String description;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private Long recipientUserId;
    private String recipientRole;
}
