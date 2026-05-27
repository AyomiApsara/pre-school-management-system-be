package com.preschool.management.service;

import com.preschool.management.dto.AiRecognitionResponse;
import com.preschool.management.dto.AttendanceResponse;
import com.preschool.management.dto.ManualAttendanceRequest;
import com.preschool.management.entity.Attendance;
import com.preschool.management.entity.Guardian;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import com.preschool.management.repository.AttendanceRepository;
import com.preschool.management.repository.GuardianRepository;
import com.preschool.management.repository.StudentRepository;
import com.preschool.management.repository.TeacherRepository;
import com.preschool.management.repository.UserRepository;
import com.preschool.management.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class AttendanceService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AttendanceService.class);

    private final AiService aiService;
    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final GuardianRepository guardianRepository;
    private final ParentCredentialEmailService parentCredentialEmailService;

    public AttendanceService(
            AiService aiService,
            StudentRepository studentRepository,
            AttendanceRepository attendanceRepository,
            TeacherRepository teacherRepository,
            UserRepository userRepository,
            GuardianRepository guardianRepository,
            ParentCredentialEmailService parentCredentialEmailService
    ) {
        this.aiService = aiService;
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.teacherRepository = teacherRepository;
        this.userRepository = userRepository;
        this.guardianRepository = guardianRepository;
        this.parentCredentialEmailService = parentCredentialEmailService;
    }

    public Map<String, Object> scanAndMarkAttendance(MultipartFile file, Double minScore) throws Exception {
        LOGGER.info("Frame received for attendance scan: name={}, size={}, contentType={}",
                file.getOriginalFilename(), file.getSize(), file.getContentType());

        double threshold = (minScore != null) ? minScore : 0.5;

        var matches = aiService.recognizeStudents(file);
        LOGGER.info("AI returned {} matches for attendance scan", matches.size());

        Map<String, Object> response = new HashMap<>();
        java.util.List<Map<String, Object>> results = new java.util.ArrayList<>();

        LocalDate today = LocalDate.now();

        for (var match : matches) {
            Map<String, Object> r = new HashMap<>();
            r.put("recognized", match.getRecognized());
            r.put("confidence", match.getScore());

            if (match.getRecognized() == null || !match.getRecognized()) {
                r.put("matched", false);
                r.put("message", "No student detected");
                results.add(r);
                continue;
            }

            if (match.getScore() == null || match.getScore() < threshold) {
                r.put("matched", false);
                r.put("message", "Low confidence");
                r.put("threshold", threshold);
                results.add(r);
                continue;
            }

            Optional<Student> studentOptional = studentRepository.findByStudentCode(match.getStudentId());
            if (studentOptional.isEmpty()) {
                r.put("matched", false);
                r.put("message", "Matched student not found in system");
                results.add(r);
                continue;
            }

            Student student = studentOptional.get();

            Optional<Attendance> existingAttendance =
                    attendanceRepository.findByStudentAndAttendanceDate(student, today);

            r.put("studentCode", student.getStudentCode());
            r.put("studentName", student.getFullName());
            r.put("confidence", match.getScore());

            if (existingAttendance.isPresent()) {
                r.put("matched", true);
                r.put("attendance", "already_marked");
                r.put("status", existingAttendance.get().getStatus());
                r.put("markedTime", existingAttendance.get().getAttendanceTime());
                r.put("emailSent", false);
                r.put("emailMessage", "Attendance already existed, so no notification was sent");
                results.add(r);
                continue;
            }

            Attendance attendance = new Attendance();
            attendance.setStudent(student);
            attendance.setAttendanceDate(today);
            attendance.setAttendanceTime(LocalTime.now().withNano(0));
            attendance.setStatus("PRESENT");
            attendance.setRecognitionScore(match.getScore());
            attendance.setMarkedBy("FACE_RECOGNITION");

            attendanceRepository.save(attendance);
            LOGGER.info("Attendance marked for studentCode={} at {}", student.getStudentCode(), attendance.getAttendanceTime());
            var notificationResult = notifyParentIfPresent(attendance);

            r.put("matched", true);
            r.put("attendance", "marked");
            r.put("status", attendance.getStatus());
            r.put("markedTime", attendance.getAttendanceTime());
            r.put("emailSent", notificationResult.sent());
            r.put("emailMessage", notificationResult.message());
            results.add(r);
        }

        response.put("success", true);
        response.put("results", results);
        return response;
    }

    public List<AttendanceResponse> getAllAttendance() {
        return attendanceRepository.findAllByOrderByAttendanceDateDescAttendanceTimeDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<AttendanceResponse> getAttendanceByDate(LocalDate date) {
        return attendanceRepository.findByAttendanceDateOrderByAttendanceTimeDesc(date)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<AttendanceResponse> getAttendanceByStudentCode(String studentCode) {
        return attendanceRepository.findByStudent_StudentCodeOrderByAttendanceDateDescAttendanceTimeDesc(studentCode)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<AttendanceResponse> getAttendanceByClassName(String className) {
    return attendanceRepository
            .findByStudent_ClassRoom_ClassNameOrderByAttendanceDateDescAttendanceTimeDesc(className)
            .stream()
            .map(this::mapToResponse)
            .toList();
}

public List<AttendanceResponse> getAttendanceByClassNameAndDate(String className, LocalDate date) {
    return attendanceRepository
            .findByStudent_ClassRoom_ClassNameAndAttendanceDateOrderByAttendanceTimeDesc(className, date)
            .stream()
            .map(this::mapToResponse)
            .toList();
}

    public List<AttendanceResponse> getTeacherAttendance(String username, LocalDate date) {
        var teacher = teacherRepository.findByUser_Username(username)
                .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found for current user"));

        Long classRoomId = teacher.getClassRoom().getId();

        if (date == null) {
            return attendanceRepository
                    .findByStudent_ClassRoom_IdOrderByAttendanceDateDescAttendanceTimeDesc(classRoomId)
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        }

        return attendanceRepository
                .findByStudent_ClassRoom_IdAndAttendanceDateOrderByAttendanceTimeDesc(classRoomId, date)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private AttendanceResponse mapToResponse(Attendance attendance) {
        AttendanceResponse response = new AttendanceResponse();
        response.setId(attendance.getId());
        response.setStudentCode(attendance.getStudent().getStudentCode());
        response.setStudentName(attendance.getStudent().getFullName());
        response.setClassName(attendance.getStudent().getClassRoom().getClassName());
        response.setAttendanceDate(attendance.getAttendanceDate());
        response.setAttendanceTime(attendance.getAttendanceTime());
        response.setStatus(attendance.getStatus());
        response.setRecognitionScore(attendance.getRecognitionScore());
        response.setMarkedBy(attendance.getMarkedBy());
        return response;
    }

    /**
     * Mark attendance manually for a student by a teacher
     * Only teachers can mark attendance for students in their assigned class
     */
    public Map<String, Object> markAttendanceManually(ManualAttendanceRequest request) {
        Map<String, Object> response = new HashMap<>();

        // Get logged-in teacher from JWT
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            response.put("success", false);
            response.put("message", "Unauthorized");
            return response;
        }

        String username = authentication.getName();
        Optional<User> userOptional = userRepository.findByUsername(username);
        if (userOptional.isEmpty()) {
            response.put("success", false);
            response.put("message", "User not found");
            return response;
        }

        Optional<Teacher> teacherOptional = teacherRepository.findByUser(userOptional.get());
        if (teacherOptional.isEmpty()) {
            response.put("success", false);
            response.put("message", "Teacher not found");
            return response;
        }

        Teacher teacher = teacherOptional.get();

        // Find student by studentCode
        Optional<Student> studentOptional = studentRepository.findByStudentCode(request.getStudentCode());
        if (studentOptional.isEmpty()) {
            response.put("success", false);
            response.put("message", "Student not found");
            return response;
        }

        Student student = studentOptional.get();

        // Verify student belongs to teacher's assigned class
        if (!student.getClassRoom().getId().equals(teacher.getClassRoom().getId())) {
            response.put("success", false);
            response.put("message", "Student does not belong to your class");
            return response;
        }

        // Check for duplicate attendance
        Optional<Attendance> existingAttendance = attendanceRepository.findByStudentAndAttendanceDate(
                student,
                request.getDate()
        );

        if (existingAttendance.isPresent()) {
            response.put("success", false);
            response.put("message", "Attendance already marked for this student today");
            response.put("emailSent", false);
            response.put("emailMessage", "Attendance already existed, so no notification was sent");
            return response;
        }

        // Create attendance record
        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setAttendanceDate(request.getDate());
        attendance.setAttendanceTime(LocalTime.now().withNano(0));
        attendance.setStatus(request.getStatus());
        attendance.setMarkedBy("MANUAL_TEACHER");

        attendanceRepository.save(attendance);
        var notificationResult = notifyParentIfPresent(attendance);

        response.put("success", true);
        response.put("message", "Attendance marked successfully");
        response.put("attendance", mapToResponse(attendance));
        response.put("emailSent", notificationResult.sent());
        response.put("emailMessage", notificationResult.message());

        return response;
    }

    /**
     * Get all students in teacher's assigned class
     */
    public List<Map<String, Object>> getStudentsByTeacherClass() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            System.out.println("[AttendanceService] Authentication failed or null");
            return List.of();
        }

        String username = authentication.getName();
        System.out.println("[AttendanceService] Getting students for user: " + username);
        
        Optional<User> userOptional = userRepository.findByUsername(username);
        if (userOptional.isEmpty()) {
            System.out.println("[AttendanceService] User not found: " + username);
            return List.of();
        }

        Optional<Teacher> teacherOptional = teacherRepository.findByUser(userOptional.get());
        if (teacherOptional.isEmpty()) {
            System.out.println("[AttendanceService] Teacher record not found for user: " + username);
            return List.of();
        }

        Teacher teacher = teacherOptional.get();
        
        if (teacher.getClassRoom() == null) {
            System.out.println("[AttendanceService] Teacher has no classroom assigned");
            return List.of();
        }

        System.out.println("[AttendanceService] Teacher classroom ID: " + teacher.getClassRoom().getId());
        
        List<Map<String, Object>> result = studentRepository.findAllByClassRoom_IdOrderByFullNameAsc(teacher.getClassRoom().getId())
                .stream()
                .map(student -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", student.getId());
                    map.put("studentCode", student.getStudentCode());
                    map.put("fullName", student.getFullName());
                    return map;
                })
                .toList();
        
        System.out.println("[AttendanceService] Returning " + result.size() + " students");
        return result;
    }

    private ParentCredentialEmailService.EmailSendResult notifyParentIfPresent(Attendance attendance) {
        if (attendance == null || attendance.getStudent() == null) {
            return new ParentCredentialEmailService.EmailSendResult(false, "Attendance or student was null");
        }

        if (attendance.getStatus() == null || !"PRESENT".equalsIgnoreCase(attendance.getStatus())) {
            return new ParentCredentialEmailService.EmailSendResult(false, "Notification only applies to PRESENT attendance");
        }

        String recipientEmail = resolveParentEmail(attendance.getStudent());
        if (recipientEmail == null || recipientEmail.isBlank()) {
            LOGGER.warn("Skipping attendance notification because no parent email was found for student {}", attendance.getStudent().getStudentCode());
            return new ParentCredentialEmailService.EmailSendResult(false, "No parent email was found for this student");
        }

        LOGGER.info("Sending attendance notification for student {} to {}", attendance.getStudent().getStudentCode(), recipientEmail);
        ParentCredentialEmailService.EmailSendResult result = parentCredentialEmailService.sendAttendanceNotification(
                recipientEmail,
                attendance.getStudent().getFullName(),
                attendance.getAttendanceDate(),
                attendance.getAttendanceTime(),
                attendance.getMarkedBy()
        );

        if (result.sent()) {
            LOGGER.info("Attendance notification sent for student {}", attendance.getStudent().getStudentCode());
        } else {
            LOGGER.warn("Attendance notification failed for student {}: {}", attendance.getStudent().getStudentCode(), result.message());
        }

        return result;
    }

    private String resolveParentEmail(Student student) {
        Set<String> recipients = new LinkedHashSet<>();

        Optional<User> parentUser = userRepository.findFirstByStudent_IdAndRoleOrderByIdAsc(student.getId(), Role.PARENT);
        parentUser.map(User::getEmail)
                .map(String::trim)
                .filter(email -> !email.isBlank())
                .ifPresent(recipients::add);

        guardianRepository.findAllByStudent_IdAndEmailIsNotNullOrderByIdAsc(student.getId())
                .stream()
                .map(Guardian::getEmail)
                .filter(email -> email != null && !email.isBlank())
                .map(String::trim)
                .forEach(recipients::add);

        if (recipients.isEmpty()) {
            return null;
        }

        return String.join(",", recipients);
    }
}