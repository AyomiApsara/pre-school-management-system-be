package com.preschool.management.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test Controller for verifying backend connectivity.
 * This controller provides simple endpoints for health checks and backend verification.
 */
@RestController
@RequestMapping("/test")
public class TestController {

    /**
     * Health check endpoint.
     * 
     * @return plain text confirmation that the backend is operational
     */
    @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
    public String healthCheck() {
        return "Backend is working";
    }
}
