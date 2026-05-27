package com.preschool.management.controller;

import com.preschool.management.dto.AttendanceResponse;
import com.preschool.management.dto.ManualAttendanceRequest;
import com.preschool.management.service.AttendanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/scan")
    public ResponseEntity<?> scanAttendance(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "minScore", required = false) Double minScore
    ) {
        try {
            return ResponseEntity.ok(attendanceService.scanAndMarkAttendance(file, minScore));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(java.util.Map.of("success", false, "message", e.getMessage()));
        }
    }

    @GetMapping
    public List<AttendanceResponse> getAllAttendance() {
        return attendanceService.getAllAttendance();
    }

    @GetMapping("/date/{date}")
    public List<AttendanceResponse> getAttendanceByDate(@PathVariable String date) {
        return attendanceService.getAttendanceByDate(LocalDate.parse(date));
    }

    @GetMapping("/student/{studentCode}")
    public List<AttendanceResponse> getAttendanceByStudentCode(@PathVariable String studentCode) {
        return attendanceService.getAttendanceByStudentCode(studentCode);
    }
    @GetMapping("/class/{className}")
    public List<AttendanceResponse> getAttendanceByClassName(@PathVariable String className) {
        return attendanceService.getAttendanceByClassName(className);
    }

    @GetMapping("/class/{className}/date/{date}")
    public List<AttendanceResponse> getAttendanceByClassNameAndDate(
            @PathVariable String className,
            @PathVariable String date
    ) {
        return attendanceService.getAttendanceByClassNameAndDate(className, LocalDate.parse(date));
    }

    @PostMapping("/manual")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Map<String, Object>> markAttendanceManually(@RequestBody ManualAttendanceRequest request) {
        Map<String, Object> response = attendanceService.markAttendanceManually(request);
        boolean success = (Boolean) response.get("success");
        return success ? ResponseEntity.ok(response) : ResponseEntity.badRequest().body(response);
    }
}