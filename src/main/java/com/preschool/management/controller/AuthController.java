package com.preschool.management.controller;

import com.preschool.management.dto.ChangePasswordRequest;
import com.preschool.management.dto.ChangePasswordResponse;
import com.preschool.management.dto.LoginRequest;
import com.preschool.management.dto.LoginResponse;
import com.preschool.management.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping({"/auth", "/api/auth"})
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * User login endpoint.
     * Authenticates user credentials and returns authentication result.
     *
     * @param request the login request containing username, password, and role
     * @return ResponseEntity containing LoginResponse with authentication result
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Changes the authenticated user's password during first login flow.
     *
     * @param request current and new password values
     * @return response indicating success or failure
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/change-password")
    public ResponseEntity<ChangePasswordResponse> changePassword(@RequestBody ChangePasswordRequest request) {
        ChangePasswordResponse response = authService.changePassword(request);
        return response.isSuccess()
                ? ResponseEntity.ok(response)
                : ResponseEntity.badRequest().body(response);
    }
}
