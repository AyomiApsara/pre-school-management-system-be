package com.preschool.management.dto;

import com.preschool.management.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for login response.
 * Contains user information and authentication status after login attempt.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    /**
     * Authentication success status.
     */
    private boolean success;

    /**
     * Response message (success or error details).
     */
    private String message;

    /**
     * Username of the authenticated user.
     */
    private String username;

    /**
     * Role of the authenticated user.
     */
    private Role role;

    /**
     * JWT token for authenticated API access.
     */
    private String token;

    /**
     * Indicates whether the user must complete first login setup.
     */
    private Boolean firstLoginRequired;
}
