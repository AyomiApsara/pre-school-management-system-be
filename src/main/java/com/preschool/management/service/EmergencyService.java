package com.preschool.management.service;

import com.preschool.management.dto.AiRecognitionMatch;
import com.preschool.management.dto.EmergencyProfileResponse;
import com.preschool.management.entity.EmergencyContact;
import com.preschool.management.entity.Guardian;
import com.preschool.management.entity.MedicalInfo;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.Teacher;
import com.preschool.management.repository.StudentRepository;
import com.preschool.management.repository.TeacherRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class EmergencyService {

    private static final double RECOGNITION_THRESHOLD = 0.5;

    private final AiService aiService;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;

    public EmergencyService(
            AiService aiService,
            StudentRepository studentRepository,
            TeacherRepository teacherRepository
    ) {
        this.aiService = aiService;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
    }

    @Transactional(readOnly = true)
    public EmergencyProfileResponse scanEmergencyProfile(MultipartFile file, Authentication authentication) throws Exception {
        Optional<AiRecognitionMatch> bestMatch = aiService.recognizeStudents(file)
                .stream()
                .filter(match -> Boolean.TRUE.equals(match.getRecognized()))
                .filter(match -> match.getStudentId() != null && !match.getStudentId().isBlank())
                .filter(match -> match.getScore() == null || match.getScore() >= RECOGNITION_THRESHOLD)
                .max(Comparator.comparing(match -> match.getScore() == null ? 0.0 : match.getScore()));

        if (bestMatch.isEmpty()) {
            return notRecognized();
        }

        Optional<Student> studentOptional = studentRepository.findByStudentCode(bestMatch.get().getStudentId());
        if (studentOptional.isEmpty()) {
            return notRecognized();
        }

        Student student = studentOptional.get();
        assertEmergencyAccess(student, authentication);

        return mapStudent(student);
    }

    private void assertEmergencyAccess(Student student, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Unauthorized");
        }

        boolean isAdmin = hasAuthority(authentication, "ROLE_ADMIN");
        if (isAdmin) {
            return;
        }

        boolean isTeacher = hasAuthority(authentication, "ROLE_TEACHER");
        if (!isTeacher) {
            throw new AccessDeniedException("Emergency access is limited to admin and teacher users");
        }

        Teacher teacher = teacherRepository.findByUser_Username(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Teacher profile not found"));

        if (teacher.getClassRoom() == null || student.getClassRoom() == null
                || !teacher.getClassRoom().getId().equals(student.getClassRoom().getId())) {
            throw new AccessDeniedException("Student is not assigned to your class");
        }
    }

    private boolean hasAuthority(Authentication authentication, String authority) {
        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority::equals);
    }

    private EmergencyProfileResponse mapStudent(Student student) {
        Guardian parent = firstGuardianById(student.getGuardians()).orElse(null);
        EmergencyContact emergencyContact = firstEmergencyContactById(student.getEmergencyContacts()).orElse(null);
        MedicalInfo medical = student.getMedicalInfo();

        EmergencyProfileResponse response = new EmergencyProfileResponse();
        response.setSuccess(true);
        response.setStudentCode(blankToEmpty(student.getStudentCode()));
        response.setStudentName(blankToEmpty(student.getFullName()));
        response.setClassName(student.getClassRoom() == null ? "" : blankToEmpty(student.getClassRoom().getClassName()));
        response.setParentName(parent == null ? "" : blankToEmpty(parent.getFullName()));
        response.setParentPhone(parent == null ? "" : blankToEmpty(parent.getMobileNo()));
        response.setParentEmail(parent == null ? "" : blankToEmpty(parent.getEmail()));
        response.setEmergencyContactName(emergencyContact == null ? "" : blankToEmpty(emergencyContact.getFullName()));
        response.setEmergencyContactPhone(emergencyContact == null ? "" : blankToEmpty(emergencyContact.getMobileNo()));
        response.setMedicalInfo(formatMedicalInfo(medical));
        response.setAllergyInfo(formatAllergyInfo(medical));
        response.setAddress(blankToEmpty(student.getAddress()));
        return response;
    }

    private Optional<Guardian> firstGuardianById(List<Guardian> guardians) {
        if (guardians == null) {
            return Optional.empty();
        }

        return guardians.stream()
                .min(Comparator.comparing(Guardian::getId, Comparator.nullsLast(Long::compareTo)));
    }

    private Optional<EmergencyContact> firstEmergencyContactById(List<EmergencyContact> contacts) {
        if (contacts == null) {
            return Optional.empty();
        }

        return contacts.stream()
                .min(Comparator.comparing(EmergencyContact::getId, Comparator.nullsLast(Long::compareTo)));
    }

    private String formatMedicalInfo(MedicalInfo medical) {
        if (medical == null) {
            return "";
        }

        StringBuilder details = new StringBuilder();
        if (Boolean.TRUE.equals(medical.getLongTermMedicine())) {
            appendDetail(details, "Long-term medicine", medical.getLongTermMedicineDetails());
        }
        if (Boolean.TRUE.equals(medical.getHasSpecialNeeds())) {
            appendDetail(details, "Special needs", medical.getSpecialNeedsDetails());
        }

        return details.isEmpty() ? "No long-term medicine or special needs recorded" : details.toString();
    }

    private String formatAllergyInfo(MedicalInfo medical) {
        if (medical == null || !Boolean.TRUE.equals(medical.getHasAllergy())) {
            return "No allergies recorded";
        }

        String details = blankToEmpty(medical.getAllergyDetails());
        return details.isBlank() ? "Allergy recorded, details not provided" : details;
    }

    private void appendDetail(StringBuilder builder, String label, String value) {
        if (!builder.isEmpty()) {
            builder.append("; ");
        }
        builder.append(label).append(": ");
        String detail = blankToEmpty(value);
        builder.append(detail.isBlank() ? "details not provided" : detail);
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private EmergencyProfileResponse notRecognized() {
        EmergencyProfileResponse response = new EmergencyProfileResponse();
        response.setSuccess(false);
        response.setMessage("Student not recognized");
        return response;
    }
}
