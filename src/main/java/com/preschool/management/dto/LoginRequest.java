package com.preschool.management.dto;

import com.preschool.management.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for user login requests.
 * Contains the credentials and role information needed for authentication.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    /**
     * Username or email for login.
     */
    private String username;

    /**
     * User password.
     */
    private String password;

    /**
     * User role for authentication context.
     */
    private Role role;
}
