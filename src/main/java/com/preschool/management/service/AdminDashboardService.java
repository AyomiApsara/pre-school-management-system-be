package com.preschool.management.service;

import com.preschool.management.dto.AdminDashboardResponse;
import com.preschool.management.dto.TodayAppointmentDTO;
import com.preschool.management.entity.AcademicYear;
import com.preschool.management.entity.Appointment;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import com.preschool.management.enums.AppointmentStatus;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.AcademicYearRepository;
import com.preschool.management.repository.AppointmentRepository;
import com.preschool.management.repository.AttendanceRepository;
import com.preschool.management.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AdminDashboardService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminDashboardService.class);

    private final AcademicYearRepository academicYearRepository;
    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final AppointmentRepository appointmentRepository;

    public AdminDashboardService(
            AcademicYearRepository academicYearRepository,
            StudentRepository studentRepository,
            AttendanceRepository attendanceRepository,
            AppointmentRepository appointmentRepository
    ) {
        this.academicYearRepository = academicYearRepository;
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        LocalDate today = LocalDate.now();
        Optional<AcademicYear> currentAcademicYearOptional = resolveCurrentAcademicYear();

        long totalStudents = 0;
        long presentCount = 0;
        if (currentAcademicYearOptional.isPresent()) {
            AcademicYear currentAcademicYear = currentAcademicYearOptional.get();
            totalStudents = countDashboardStudents(currentAcademicYear);
            presentCount = attendanceRepository.countPresentForAcademicYear(today, "PRESENT", currentAcademicYear.getId());
        }
        long absentCount = Math.max(totalStudents - presentCount, 0);
        long openAppointments = appointmentRepository.countByStatusIn(List.of(
                AppointmentStatus.PENDING,
                AppointmentStatus.APPROVED
        ));

        AdminDashboardResponse response = new AdminDashboardResponse();
        response.setTotalStudentsCurrentYear(totalStudents);
        response.setTodayPresentCount(presentCount);
        response.setTodayAbsentCount(absentCount);
        response.setOpenAppointmentsCount(openAppointments);
        response.setPresentPercentage(calculatePercentage(presentCount, totalStudents));
        response.setAbsentPercentage(calculatePercentage(absentCount, totalStudents));
        response.setTodayAppointments(
                appointmentRepository.findAllByAppointmentDateOrderByAppointmentTimeAsc(today)
                        .stream()
                        .map(this::mapTodayAppointment)
                        .toList()
        );

        LOGGER.info(
                "Admin dashboard counts calculated: academicYear={}, totalStudents={}, present={}, absent={}, openAppointments={}",
                currentAcademicYearOptional.map(AcademicYear::getYearName).orElse("none"),
                totalStudents,
                presentCount,
                absentCount,
                openAppointments
        );

        return response;
    }

    private Optional<AcademicYear> resolveCurrentAcademicYear() {
        List<AcademicYear> activeYears = academicYearRepository.findAllByActiveTrueOrderByCreatedAtDesc();
        Optional<AcademicYear> academicYearOptional = activeYears.stream()
                .filter(academicYear -> countDashboardStudents(academicYear) > 0)
                .findFirst()
                .or(() -> activeYears.stream().findFirst())
                .or(() -> academicYearRepository.findAll()
                        .stream()
                        .sorted((left, right) -> compareCreatedAtDesc(left.getCreatedAt(), right.getCreatedAt()))
                        .filter(academicYear -> countDashboardStudents(academicYear) > 0)
                        .findFirst())
                .or(() -> academicYearRepository.findTopByOrderByCreatedAtDesc());

        if (academicYearOptional.isEmpty()) {
            LOGGER.warn("No academic year found for admin dashboard");
            return Optional.empty();
        }

        AcademicYear academicYear = academicYearOptional.get();

        LOGGER.info(
                "Current academic year found for admin dashboard: id={}, yearName={}, active={}",
                academicYear.getId(),
                academicYear.getYearName(),
                academicYear.getActive()
        );
        return academicYearOptional;
    }

    private long countDashboardStudents(AcademicYear academicYear) {
        if (academicYear == null || academicYear.getId() == null) {
            return 0;
        }

        return studentRepository.countDashboardStudentsByAcademicYear(academicYear.getId());
    }

    private int compareCreatedAtDesc(LocalDateTime left, LocalDateTime right) {
        if (left == null && right == null) {
            return 0;
        }

        if (left == null) {
            return 1;
        }

        if (right == null) {
            return -1;
        }

        return right.compareTo(left);
    }

    private double calculatePercentage(long count, long total) {
        if (total <= 0) {
            return 0;
        }

        return Math.round(((double) count / (double) total) * 10000.0) / 100.0;
    }

    private TodayAppointmentDTO mapTodayAppointment(Appointment appointment) {
        TodayAppointmentDTO dto = new TodayAppointmentDTO();
        dto.setId(appointment.getId());
        dto.setTitle(appointment.getTitle());
        dto.setAppointmentDate(appointment.getAppointmentDate());
        dto.setAppointmentTime(appointment.getAppointmentTime());
        dto.setRequesterName(buildDisplayName(appointment.getRequester()));
        dto.setRequesterRole(appointment.getRequesterRole() == null ? "" : appointment.getRequesterRole().name());
        dto.setRecipientName(buildDisplayName(appointment.getRecipient()));
        dto.setRecipientRole(appointment.getRecipientRole() == null ? "" : appointment.getRecipientRole().name());
        dto.setStatus(appointment.getStatus() == null ? "" : appointment.getStatus().name());
        return dto;
    }

    private String buildDisplayName(User user) {
        if (user == null) {
            return "";
        }

        if (user.getRole() == Role.TEACHER && user.getTeacher() != null) {
            Teacher teacher = user.getTeacher();
            return (blankToEmpty(teacher.getFirstName()) + " " + blankToEmpty(teacher.getLastName())).trim();
        }

        if (user.getRole() == Role.PARENT && user.getStudent() != null) {
            Student student = user.getStudent();
            return "Parent of " + blankToEmpty(student.getFullName());
        }

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            return user.getUsername() + " (" + user.getEmail() + ")";
        }

        return blankToEmpty(user.getUsername());
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
