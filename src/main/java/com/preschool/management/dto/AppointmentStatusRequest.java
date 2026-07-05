package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class AppointmentStatusRequest {
    private String status;
    private String responseMessage;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
}
