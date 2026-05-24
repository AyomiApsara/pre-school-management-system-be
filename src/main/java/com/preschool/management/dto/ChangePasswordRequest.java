package com.preschool.management.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for changing the authenticated user's password.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordRequest {

    /**
     * Current password entered by the user.
     */
    private String currentPassword;

    /**
     * New password to store after validation.
     */
    private String newPassword;
}