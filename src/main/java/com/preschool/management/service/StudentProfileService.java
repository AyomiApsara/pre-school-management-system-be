package com.preschool.management.service;

import com.preschool.management.dto.StudentProfileResponse;
import com.preschool.management.dto.StudentSummaryResponse;
import com.preschool.management.entity.EmergencyContact;
import com.preschool.management.entity.Guardian;
import com.preschool.management.entity.MedicalInfo;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.StudentFaceImage;
import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import com.preschool.management.enums.GuardianType;
import com.preschool.management.enums.ImageType;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.StudentFaceImageRepository;
import com.preschool.management.repository.StudentRepository;
import com.preschool.management.repository.TeacherRepository;
import com.preschool.management.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class StudentProfileService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final StudentFaceImageRepository studentFaceImageRepository;

    public StudentProfileService(
            StudentRepository studentRepository,
            TeacherRepository teacherRepository,
            UserRepository userRepository,
            StudentFaceImageRepository studentFaceImageRepository
    ) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.userRepository = userRepository;
        this.studentFaceImageRepository = studentFaceImageRepository;
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getStudentProfile(String studentCode, String username, Role role) {
        Student student = studentRepository.findByStudentCode(studentCode)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        if (role == Role.TEACHER) {
            assertTeacherCanViewStudent(username, student);
        } else if (role != Role.ADMIN) {
            throw new AccessDeniedException("Admin or teacher access required");
        }

        return mapProfile(student);
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getParentChildProfile(String username) {
        User parentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Parent user not found"));

        if (parentUser.getRole() != Role.PARENT) {
            throw new AccessDeniedException("Parent access required");
        }

        if (parentUser.getStudent() == null) {
            throw new IllegalStateException("No child linked to this parent account");
        }

        return mapProfile(parentUser.getStudent());
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryResponse> getAllStudentSummaries() {
        return studentRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Student::getFullName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(this::mapSummary)
                .toList();
    }

    private void assertTeacherCanViewStudent(String username, Student student) {
        Teacher teacher = teacherRepository.findByUser_Username(username)
                .orElseThrow(() -> new AccessDeniedException("Teacher profile not found"));

        if (teacher.getClassRoom() == null || student.getClassRoom() == null
                || !teacher.getClassRoom().getId().equals(student.getClassRoom().getId())) {
            throw new AccessDeniedException("Student is not assigned to your class");
        }
    }

    private StudentProfileResponse mapProfile(Student student) {
        Guardian father = findGuardian(student, GuardianType.FATHER).orElse(null);
        Guardian mother = findGuardian(student, GuardianType.MOTHER).orElse(null);
        EmergencyContact emergencyContact = firstEmergencyContact(student).orElse(null);
        MedicalInfo medicalInfo = student.getMedicalInfo();

        StudentProfileResponse response = new StudentProfileResponse();
        response.setStudentCode(blankToEmpty(student.getStudentCode()));
        response.setFullName(blankToEmpty(student.getFullName()));
        response.setClassName(student.getClassRoom() == null ? "" : blankToEmpty(student.getClassRoom().getClassName()));
        response.setRollNo("");
        response.setDateOfBirth(student.getDateOfBirth());
        response.setGender(student.getGender() == null ? "" : toTitleCase(student.getGender().name()));
        response.setReligion(blankToEmpty(student.getReligion()));
        response.setAddress(blankToEmpty(student.getAddress()));
        response.setProfileImageUrl(buildProfileImageUrl(student));

        response.setFatherName(father == null ? "" : blankToEmpty(father.getFullName()));
        response.setFatherPhone(father == null ? "" : blankToEmpty(father.getMobileNo()));
        response.setFatherProfession(father == null ? "" : blankToEmpty(father.getProfession()));
        response.setMotherName(mother == null ? "" : blankToEmpty(mother.getFullName()));
        response.setMotherPhone(mother == null ? "" : blankToEmpty(mother.getMobileNo()));
        response.setMotherProfession(mother == null ? "" : blankToEmpty(mother.getProfession()));
        response.setParentEmail(resolveParentEmail(student, father, mother));

        response.setEmergencyContactName(emergencyContact == null ? "" : blankToEmpty(emergencyContact.getFullName()));
        response.setEmergencyContactPhone(emergencyContact == null ? "" : blankToEmpty(emergencyContact.getMobileNo()));
        response.setEmergencyContactRelationship(emergencyContact == null ? "" : blankToEmpty(emergencyContact.getRelationshipToChild()));

        response.setMedicalConditions(formatMedicalConditions(medicalInfo));
        response.setAllergies(formatAllergies(medicalInfo));
        response.setCurrentMedications(formatCurrentMedications(medicalInfo));
        response.setSpecialNotes(formatSpecialNotes(medicalInfo));

        response.setAcademicYear(student.getAcademicYear() == null ? "" : blankToEmpty(student.getAcademicYear().getYearName()));
        response.setAdmissionDate(student.getAdmissionDate());
        response.setStatus(Boolean.FALSE.equals(student.getActive()) ? "Inactive" : "Active");
        response.setClassTeacherName(resolveClassTeacherName(student));
        return response;
    }

    private StudentSummaryResponse mapSummary(Student student) {
        StudentSummaryResponse response = new StudentSummaryResponse();
        response.setId(student.getId());
        response.setStudentCode(blankToEmpty(student.getStudentCode()));
        response.setFullName(blankToEmpty(student.getFullName()));
        response.setClassName(student.getClassRoom() == null ? "" : blankToEmpty(student.getClassRoom().getClassName()));
        response.setStatus(Boolean.FALSE.equals(student.getActive()) ? "Inactive" : "Active");
        return response;
    }

    private Optional<Guardian> findGuardian(Student student, GuardianType guardianType) {
        if (student.getGuardians() == null) {
            return Optional.empty();
        }

        return student.getGuardians()
                .stream()
                .filter(guardian -> guardian.getGuardianType() == guardianType)
                .min(Comparator.comparing(Guardian::getId, Comparator.nullsLast(Long::compareTo)));
    }

    private Optional<EmergencyContact> firstEmergencyContact(Student student) {
        if (student.getEmergencyContacts() == null) {
            return Optional.empty();
        }

        return student.getEmergencyContacts()
                .stream()
                .min(Comparator.comparing(EmergencyContact::getId, Comparator.nullsLast(Long::compareTo)));
    }

    private String resolveParentEmail(Student student, Guardian father, Guardian mother) {
        Optional<User> parentUser = userRepository.findFirstByStudent_IdAndRoleOrderByIdAsc(student.getId(), Role.PARENT);
        if (parentUser.isPresent() && parentUser.get().getEmail() != null && !parentUser.get().getEmail().isBlank()) {
            return parentUser.get().getEmail().trim();
        }

        if (father != null && father.getEmail() != null && !father.getEmail().isBlank()) {
            return father.getEmail().trim();
        }

        if (mother != null && mother.getEmail() != null && !mother.getEmail().isBlank()) {
            return mother.getEmail().trim();
        }

        return "";
    }

    private String resolveClassTeacherName(Student student) {
        if (student.getClassRoom() == null) {
            return "";
        }

        return teacherRepository.findFirstByClassRoom_IdAndActiveTrueOrderByIdAsc(student.getClassRoom().getId())
                .map(teacher -> (blankToEmpty(teacher.getFirstName()) + " " + blankToEmpty(teacher.getLastName())).trim())
                .orElse("");
    }

    private String buildProfileImageUrl(Student student) {
        Optional<StudentFaceImage> frontImage = studentFaceImageRepository.findByStudentId(student.getId())
                .stream()
                .filter(image -> image.getImageType() == ImageType.FRONT)
                .findFirst();

        if (frontImage.isEmpty()) {
            return "";
        }

        Path imagePath = Path.of(frontImage.get().getImagePath()).toAbsolutePath().normalize();
        if (!Files.exists(imagePath)) {
            return "";
        }

        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/files/students/")
                .path(student.getStudentCode())
                .path("/front.jpg")
                .toUriString();
    }

    private String formatMedicalConditions(MedicalInfo medicalInfo) {
        if (medicalInfo == null || !Boolean.TRUE.equals(medicalInfo.getHasSpecialNeeds())) {
            return "";
        }

        return blankToEmpty(medicalInfo.getSpecialNeedsDetails());
    }

    private String formatAllergies(MedicalInfo medicalInfo) {
        if (medicalInfo == null || !Boolean.TRUE.equals(medicalInfo.getHasAllergy())) {
            return "";
        }

        return blankToEmpty(medicalInfo.getAllergyDetails());
    }

    private String formatCurrentMedications(MedicalInfo medicalInfo) {
        if (medicalInfo == null || !Boolean.TRUE.equals(medicalInfo.getLongTermMedicine())) {
            return "";
        }

        return blankToEmpty(medicalInfo.getLongTermMedicineDetails());
    }

    private String formatSpecialNotes(MedicalInfo medicalInfo) {
        if (medicalInfo == null || !Boolean.TRUE.equals(medicalInfo.getHasSpecialNeeds())) {
            return "";
        }

        return blankToEmpty(medicalInfo.getSpecialNeedsDetails());
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String toTitleCase(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String lower = value.toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
