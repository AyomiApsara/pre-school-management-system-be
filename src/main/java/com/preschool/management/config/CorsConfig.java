package com.preschool.management.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS (Cross-Origin Resource Sharing) configuration for the backend.
 * Allows the React frontend running on localhost:5173 to make API requests.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /**
     * Configure CORS settings for all endpoints.
     * 
     * @param registry the CORS registry
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry
            // Apply CORS to all API endpoints
            .addMapping("/**")
            // Allow requests from React frontend
            .allowedOriginPatterns("http://localhost:*")
            // Allow specific HTTP methods
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            // Allow all headers
            .allowedHeaders("*")
            // Allow credentials (cookies, authorization headers)
            .allowCredentials(true)
            // Cache preflight requests for 1 hour
            .maxAge(3600);
    }
}