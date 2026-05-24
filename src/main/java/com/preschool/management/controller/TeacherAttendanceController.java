package com.preschool.management.controller;

import com.preschool.management.dto.AttendanceResponse;
import com.preschool.management.service.AttendanceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/teacher")
public class TeacherAttendanceController {

    private final AttendanceService attendanceService;

    public TeacherAttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasRole('TEACHER')")
    public List<AttendanceResponse> getTeacherAttendance(
            @RequestParam(required = false) String date,
            Authentication authentication
    ) {
        LocalDate parsedDate = (date == null || date.isBlank()) ? null : LocalDate.parse(date);
        return attendanceService.getTeacherAttendance(authentication.getName(), parsedDate);
    }
}
