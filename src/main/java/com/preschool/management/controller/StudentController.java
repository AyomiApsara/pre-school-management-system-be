package com.preschool.management.controller;

import com.preschool.management.dto.StudentRegistrationRequest;
import com.preschool.management.dto.StudentRegistrationResponse;
import com.preschool.management.service.StudentService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping("/register")
    public StudentRegistrationResponse registerStudent(@RequestBody StudentRegistrationRequest request) {
        return studentService.registerStudent(request);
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
}