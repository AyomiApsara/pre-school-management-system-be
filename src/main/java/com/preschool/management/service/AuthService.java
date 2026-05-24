package com.preschool.management.service;

import com.preschool.management.dto.ChangePasswordRequest;
import com.preschool.management.dto.ChangePasswordResponse;
import com.preschool.management.dto.LoginRequest;
import com.preschool.management.dto.LoginResponse;
import com.preschool.management.entity.User;
import com.preschool.management.security.JwtService;
import com.preschool.management.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Authentication service for handling user login operations.
 * Provides authentication logic for the preschool management system.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Authenticates a user based on login credentials.
     * Performs validation checks for username and password only.
     *
     * @param request the login request containing credentials
     * @return LoginResponse with authentication result
     */
    public LoginResponse login(LoginRequest request) {
        // Find user by username
        Optional<User> userOptional = userRepository.findByUsername(request.getUsername());

        // Check if user exists
        if (userOptional.isEmpty()) {
            return new LoginResponse(false, "User not found", null, null, null, null);
        }

        User user = userOptional.get();

        // Check if user is active
        if (!user.getActive()) {
            return new LoginResponse(false, "User is inactive", null, null, null, null);
        }

        // Check password with BCrypt support and fallback for legacy plain-text records
        String storedPassword = user.getPassword();
        boolean validPassword = passwordEncoder.matches(request.getPassword(), storedPassword);

        if (!validPassword && storedPassword.equals(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            userRepository.save(user);
            validPassword = true;
        }

        if (!validPassword) {
            return new LoginResponse(false, "Invalid password", null, null, null, null);
        }

        String token = jwtService.generateToken(user.getUsername(), user.getRole());

        // All validations passed
        return new LoginResponse(
            true,
            "Login successful",
            user.getUsername(),
            user.getRole(),
            token,
            user.getFirstLoginRequired()
        );
    }

    /**
     * Changes the current authenticated user's password.
     *
     * @param request the current and new password values
     * @return response describing the result
     */
    public ChangePasswordResponse changePassword(ChangePasswordRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return new ChangePasswordResponse(false, "Unauthorized");
        }

        String username = authentication.getName();
        Optional<User> userOptional = userRepository.findByUsername(username);

        if (userOptional.isEmpty()) {
            return new ChangePasswordResponse(false, "User not found");
        }

        User user = userOptional.get();

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            return new ChangePasswordResponse(false, "Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setFirstLoginRequired(false);
        userRepository.save(user);

        return new ChangePasswordResponse(true, "Password changed successfully");
    }
}
