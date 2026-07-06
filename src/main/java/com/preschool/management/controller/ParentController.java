package com.preschool.management.controller;

import com.preschool.management.dto.ParentAttendanceTodayResponse;
import com.preschool.management.dto.ParentChildResponse;
import com.preschool.management.dto.StudentProfileResponse;
import com.preschool.management.service.ParentDashboardService;
import com.preschool.management.service.StudentProfileService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/parent")
public class ParentController {

    private final ParentDashboardService parentDashboardService;
    private final StudentProfileService studentProfileService;

    public ParentController(ParentDashboardService parentDashboardService, StudentProfileService studentProfileService) {
        this.parentDashboardService = parentDashboardService;
        this.studentProfileService = studentProfileService;
    }

    @GetMapping("/child")
    @PreAuthorize("hasRole('PARENT')")
    public ResponseEntity<ParentChildResponse> getChildProfile(HttpServletRequest request) {
        String username = request.getUserPrincipal().getName();
        return ResponseEntity.ok(parentDashboardService.getChildProfile(username, request));
    }

    @GetMapping("/attendance/today")
    @PreAuthorize("hasRole('PARENT')")
    public ResponseEntity<ParentAttendanceTodayResponse> getTodayAttendance(HttpServletRequest request) {
        String username = request.getUserPrincipal().getName();
        return ResponseEntity.ok(parentDashboardService.getTodayAttendance(username));
    }

    @GetMapping("/child/profile")
    @PreAuthorize("hasRole('PARENT')")
    public ResponseEntity<StudentProfileResponse> getChildFullProfile(HttpServletRequest request) {
        String username = request.getUserPrincipal().getName();
        return ResponseEntity.ok(studentProfileService.getParentChildProfile(username));
    }
}
