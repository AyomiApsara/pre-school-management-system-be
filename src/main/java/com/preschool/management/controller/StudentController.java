package com.preschool.management.controller;

import com.preschool.management.dto.StudentRegistrationRequest;
import com.preschool.management.dto.StudentRegistrationResponse;
import com.preschool.management.dto.StudentProfileResponse;
import com.preschool.management.dto.StudentSummaryResponse;
import com.preschool.management.enums.Role;
import com.preschool.management.service.StudentProfileService;
import com.preschool.management.service.StudentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/students")
public class StudentController {

    private final StudentService studentService;
    private final StudentProfileService studentProfileService;

    public StudentController(StudentService studentService, StudentProfileService studentProfileService) {
        this.studentService = studentService;
        this.studentProfileService = studentProfileService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<StudentSummaryResponse> getStudents() {
        return studentProfileService.getAllStudentSummaries();
    }

    @PostMapping("/register")
    public StudentRegistrationResponse registerStudent(@RequestBody StudentRegistrationRequest request) {
        return studentService.registerStudent(request);
    }

    @GetMapping("/{studentCode}/profile")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<?> getStudentProfile(@PathVariable String studentCode, Authentication authentication) {
        try {
            Role role = resolveRole(authentication);
            StudentProfileResponse response = studentProfileService.getStudentProfile(
                    studentCode,
                    authentication.getName(),
                    role
            );
            return ResponseEntity.ok(response);
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/next-form-number")
    public Map<String, String> getNextFormNumber() {
        return Map.of("nextFormNumber", studentService.getNextFormNumber());
    }

    @GetMapping("/next-student-code")
    public Map<String, String> getNextStudentCode() {
        return Map.of("nextStudentCode", studentService.getNextStudentCode());
    }

    @GetMapping("/academic-years")
    public Map<String, java.util.List<String>> getAcademicYears() {
        return Map.of("academicYears", studentService.getAcademicYearOptions());
    }

    private Role resolveRole(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Unauthorized");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (isAdmin) {
            return Role.ADMIN;
        }

        boolean isTeacher = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_TEACHER".equals(authority.getAuthority()));
        if (isTeacher) {
            return Role.TEACHER;
        }

        throw new AccessDeniedException("Admin or teacher access required");
    }
}
