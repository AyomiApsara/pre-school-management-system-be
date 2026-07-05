package com.preschool.management.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AppointmentRecipientResponse {
    private Long userId;
    private String username;
    private String displayName;
    private String role;
}
