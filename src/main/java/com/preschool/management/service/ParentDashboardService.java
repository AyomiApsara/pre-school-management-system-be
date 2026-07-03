package com.preschool.management.service;

import com.preschool.management.dto.DailyTaskResponse;
import com.preschool.management.dto.ParentAttendanceTodayResponse;
import com.preschool.management.dto.ParentChildResponse;
import com.preschool.management.entity.Attendance;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.User;
import com.preschool.management.enums.ImageType;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.AttendanceRepository;
import com.preschool.management.repository.StudentFaceImageRepository;
import com.preschool.management.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

@Service
public class ParentDashboardService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final StudentFaceImageRepository studentFaceImageRepository;
    private final DailyTaskService dailyTaskService;

    public ParentDashboardService(UserRepository userRepository,
                                  AttendanceRepository attendanceRepository,
                                  StudentFaceImageRepository studentFaceImageRepository,
                                  DailyTaskService dailyTaskService) {
        this.userRepository = userRepository;
        this.attendanceRepository = attendanceRepository;
        this.studentFaceImageRepository = studentFaceImageRepository;
        this.dailyTaskService = dailyTaskService;
    }

    public ParentChildResponse getChildProfile(String username, HttpServletRequest request) {
        User parentUser = resolveParentUser(username);
        Student student = parentUser.getStudent();

        ParentChildResponse response = new ParentChildResponse();
        response.setStudentCode(student.getStudentCode());
        response.setFullName(student.getFullName());
        response.setClassName(student.getClassRoom().getClassName());
        response.setProfileImageUrl(buildProfileImageUrl(student, request));
        return response;
    }

    public ParentAttendanceTodayResponse getTodayAttendance(String username) {
        User parentUser = resolveParentUser(username);
        Student student = parentUser.getStudent();
        LocalDate today = LocalDate.now();

        Optional<Attendance> attendanceOptional = attendanceRepository.findByStudentAndAttendanceDate(student, today);

        if (attendanceOptional.isEmpty()) {
            ParentAttendanceTodayResponse response = new ParentAttendanceTodayResponse();
            response.setMarked(false);
            response.setStatus("NOT_MARKED");
            response.setDate(today);
            response.setMessage("Attendance not marked yet");
            return response;
        }

        Attendance attendance = attendanceOptional.get();
        ParentAttendanceTodayResponse response = new ParentAttendanceTodayResponse();
        response.setMarked(true);
        response.setStatus(attendance.getStatus());
        response.setDate(attendance.getAttendanceDate());
        response.setMarkedTime(attendance.getAttendanceTime() != null ? attendance.getAttendanceTime().format(TIME_FORMATTER) : null);
        response.setMarkedBy(attendance.getMarkedBy());
        return response;
    }

    public DailyTaskResponse getLatestDailyTask(String username) {
        return dailyTaskService.getLatestParentDailyTask(username).orElse(null);
    }

    private User resolveParentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Parent user not found"));

        if (user.getRole() != Role.PARENT) {
            throw new IllegalArgumentException("Parent access required");
        }

        if (user.getStudent() == null) {
            throw new IllegalStateException("No child linked to this parent account");
        }

        return user;
    }

    private String buildProfileImageUrl(Student student, HttpServletRequest request) {
        boolean hasFrontImage = studentFaceImageRepository.findByStudentId(student.getId())
                .stream()
                .anyMatch(image -> image.getImageType() == ImageType.FRONT);

        Path frontImagePath = resolveFrontImagePath(student.getStudentCode());
        if (!hasFrontImage || !Files.exists(frontImagePath)) {
            return null;
        }

        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/files/students/")
                .path(student.getStudentCode())
                .path("/front.jpg")
                .toUriString();
    }

    private Path resolveFrontImagePath(String studentCode) {
        return Paths.get("storage", "students", studentCode, "front.jpg").toAbsolutePath().normalize();
    }
}