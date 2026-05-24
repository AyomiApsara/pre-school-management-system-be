package com.preschool.management.controller;

import com.preschool.management.service.AttendanceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/teacher")
public class TeacherProfileController {

    private final AttendanceService attendanceService;

    public TeacherProfileController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/students")
    @PreAuthorize("hasRole('TEACHER')")
    public List<Map<String, Object>> getMyClassStudents() {
        return attendanceService.getStudentsByTeacherClass();
    }
}
