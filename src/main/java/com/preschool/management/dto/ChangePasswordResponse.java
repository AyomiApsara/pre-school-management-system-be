package com.preschool.management.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response body for password change operations.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordResponse {

    /**
     * Indicates whether the password change was successful.
     */
    private boolean success;

    /**
     * Human-readable result message.
     */
    private String message;
}