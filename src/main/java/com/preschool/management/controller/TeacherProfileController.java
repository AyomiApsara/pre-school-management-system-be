package com.preschool.management.controller;

import com.preschool.management.dto.DailyTaskResponse;
import com.preschool.management.service.AttendanceService;
import com.preschool.management.service.DailyTaskService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/teacher")
public class TeacherProfileController {

    private final AttendanceService attendanceService;
    private final DailyTaskService dailyTaskService;

    public TeacherProfileController(AttendanceService attendanceService, DailyTaskService dailyTaskService) {
        this.attendanceService = attendanceService;
        this.dailyTaskService = dailyTaskService;
    }

    @GetMapping("/students")
    @PreAuthorize("hasRole('TEACHER')")
    public List<Map<String, Object>> getMyClassStudents() {
        return attendanceService.getStudentsByTeacherClass();
    }

    @GetMapping("/class")
    @PreAuthorize("hasRole('TEACHER')")
    public DailyTaskResponse.TeacherClassResponse getMyClass(Authentication authentication) {
        return dailyTaskService.getTeacherClassInfo(authentication.getName());
    }
}
