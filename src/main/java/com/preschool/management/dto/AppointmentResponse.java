package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Setter
public class AppointmentResponse {
    private Long id;
    private String title;
    private String description;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private Long requesterUserId;
    private Long recipientUserId;
    private String requesterName;
    private String recipientName;
    private String requesterRole;
    private String recipientRole;
    private String status;
    private String responseMessage;
    private boolean canRespond;
    private boolean canDelete;
    private String viewerRelation;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
