package com.preschool.management.service;

import com.preschool.management.dto.TeacherResponseDTO;
import com.preschool.management.entity.ClassRoom;
import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.ClassRoomRepository;
import com.preschool.management.repository.TeacherRepository;
import com.preschool.management.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;

@Service
public class TeacherService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TeacherService.class);
    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$%";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final TeacherRepository teacherRepository;
    private final ClassRoomRepository classRoomRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ParentCredentialEmailService parentCredentialEmailService;

    public TeacherService(
            TeacherRepository teacherRepository,
            ClassRoomRepository classRoomRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            ParentCredentialEmailService parentCredentialEmailService
    ) {
        this.teacherRepository = teacherRepository;
        this.classRoomRepository = classRoomRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.parentCredentialEmailService = parentCredentialEmailService;
    }

    public List<TeacherResponseDTO> getAllTeachers() {
        return teacherRepository.findAll().stream()
            .sorted(Comparator.comparing(Teacher::getTeacherCode))
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public TeacherResponseDTO registerTeacher(
            String firstName,
            String lastName,
            String email,
            String phone,
            String address,
            String qualification,
            Long classRoomId,
            MultipartFile educationalDocument,
            MultipartFile trainingLetter
    ) throws IOException {
        validateTeacherInput(firstName, lastName, email, classRoomId);

        if (educationalDocument == null || educationalDocument.isEmpty()) {
            throw new IllegalArgumentException("Educational document is required");
        }
        if (trainingLetter == null || trainingLetter.isEmpty()) {
            throw new IllegalArgumentException("Training letter is required");
        }

        if (teacherRepository.existsByEmail(email.trim())) {
            throw new IllegalArgumentException("Teacher email already exists");
        }

        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() -> new IllegalArgumentException("Class room not found"));

        String teacherCode = generateNextTeacherCode();
        LOGGER.info("Teacher code generated: {}", teacherCode);

        Path teacherFolder = Paths.get("storage", "teachers", teacherCode);
        Files.createDirectories(teacherFolder);

        String educationalPath = saveFile(
                educationalDocument,
                teacherFolder.resolve("education_document.pdf")
        );
        String trainingPath = saveFile(
                trainingLetter,
                teacherFolder.resolve("training_letter.pdf")
        );
        LOGGER.info("Teacher documents saved for {}: education={}, training={}", teacherCode, educationalPath, trainingPath);

        String temporaryPassword = generateTemporaryPassword(12);

        User user = new User();
        user.setUsername(teacherCode);
        user.setEmail(email.trim());
        user.setPassword(passwordEncoder.encode(temporaryPassword));
        user.setRole(Role.TEACHER);
        user.setActive(true);
        user.setFirstLoginRequired(true);
        userRepository.save(user);
        LOGGER.info("Teacher user account created: username={} role={}", teacherCode, Role.TEACHER);

        Teacher teacher = new Teacher();
        teacher.setTeacherCode(teacherCode);
        teacher.setFirstName(firstName.trim());
        teacher.setLastName(lastName.trim());
        teacher.setEmail(email.trim());
        teacher.setPhone(trimToNull(phone));
        teacher.setAddress(trimToNull(address));
        teacher.setQualification(trimToNull(qualification));
        teacher.setEducationalDocumentPath(educationalPath);
        teacher.setTrainingLetterPath(trainingPath);
        teacher.setClassRoom(classRoom);
        teacher.setUser(user);
        teacher.setActive(true);

        Teacher saved = teacherRepository.save(teacher);

        ParentCredentialEmailService.EmailSendResult emailResult =
                parentCredentialEmailService.sendTeacherCredentials(
                        saved.getEmail(),
                        saved.getFirstName() + " " + saved.getLastName(),
                        saved.getTeacherCode(),
                        temporaryPassword
                );

        if (emailResult.sent()) {
            LOGGER.info("Teacher credential email sent for {}", saved.getTeacherCode());
        } else {
            LOGGER.warn("Teacher credential email failed for {}: {}", saved.getTeacherCode(), emailResult.message());
        }

        return mapToResponse(saved);
    }

    @Transactional
    public TeacherResponseDTO updateTeacher(
            Long teacherId,
            String firstName,
            String lastName,
            String email,
            String phone,
            String address,
            String qualification,
            Long classRoomId,
            MultipartFile educationalDocument,
            MultipartFile trainingLetter
    ) throws IOException {
        if (teacherId == null) {
            throw new IllegalArgumentException("Teacher id is required");
        }

        validateTeacherInput(firstName, lastName, email, classRoomId);

        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found"));

        String normalizedEmail = email.trim();
        teacherRepository.findByEmail(normalizedEmail)
                .filter(existing -> !existing.getId().equals(teacherId))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("Teacher email already exists");
                });

        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() -> new IllegalArgumentException("Class room not found"));

        Path teacherFolder = Paths.get("storage", "teachers", teacher.getTeacherCode());
        Files.createDirectories(teacherFolder);

        if (educationalDocument != null && !educationalDocument.isEmpty()) {
            String educationalPath = saveFile(
                    educationalDocument,
                    teacherFolder.resolve("education_document.pdf")
            );
            teacher.setEducationalDocumentPath(educationalPath);
            LOGGER.info("Educational document updated for {}", teacher.getTeacherCode());
        }

        if (trainingLetter != null && !trainingLetter.isEmpty()) {
            String trainingPath = saveFile(
                    trainingLetter,
                    teacherFolder.resolve("training_letter.pdf")
            );
            teacher.setTrainingLetterPath(trainingPath);
            LOGGER.info("Training letter updated for {}", teacher.getTeacherCode());
        }

        teacher.setFirstName(firstName.trim());
        teacher.setLastName(lastName.trim());
        teacher.setEmail(normalizedEmail);
        teacher.setPhone(trimToNull(phone));
        teacher.setAddress(trimToNull(address));
        teacher.setQualification(trimToNull(qualification));
        teacher.setClassRoom(classRoom);

        User user = teacher.getUser();
        user.setEmail(normalizedEmail);
        userRepository.save(user);

        Teacher saved = teacherRepository.save(teacher);
        LOGGER.info("Teacher profile updated: {}", saved.getTeacherCode());
        return mapToResponse(saved);
    }

    @Transactional
    public void deleteTeacher(Long teacherId) {
        if (teacherId == null) {
            throw new IllegalArgumentException("Teacher id is required");
        }

        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found"));

        User user = teacher.getUser();
        String teacherCode = teacher.getTeacherCode();

        teacherRepository.delete(teacher);

        if (user != null) {
            userRepository.delete(user);
        }

        LOGGER.info("Teacher deleted: {}", teacherCode);
    }

    private void validateTeacherInput(
            String firstName,
            String lastName,
            String email,
            Long classRoomId
    ) {
        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException("First name is required");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Last name is required");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (classRoomId == null) {
            throw new IllegalArgumentException("Class room is required");
        }
    }

    private String generateNextTeacherCode() {
        // Get max code from teachers table
        int maxTeacherCode = teacherRepository.findAll().stream()
                .map(Teacher::getTeacherCode)
                .mapToInt(code -> {
                    try {
                        return Integer.parseInt(code.substring(1));
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        
        // Get max code from users table (teacher usernames start with T)
        int maxUserCode = userRepository.findAll().stream()
                .map(User::getUsername)
                .filter(username -> username != null && username.startsWith("T") && username.length() == 4)
                .mapToInt(code -> {
                    try {
                        return Integer.parseInt(code.substring(1));
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        
        int nextCode = Math.max(maxTeacherCode, maxUserCode) + 1;
        return String.format("T%03d", nextCode);
    }

    private String saveFile(MultipartFile file, Path targetPath) throws IOException {
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return targetPath.toString();
    }

    private String generateTemporaryPassword(int length) {
        StringBuilder password = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            int index = SECURE_RANDOM.nextInt(TEMP_PASSWORD_CHARS.length());
            password.append(TEMP_PASSWORD_CHARS.charAt(index));
        }

        return password.toString();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private TeacherResponseDTO mapToResponse(Teacher teacher) {
        TeacherResponseDTO dto = new TeacherResponseDTO();
        dto.setId(teacher.getId());
        dto.setTeacherCode(teacher.getTeacherCode());
        dto.setFirstName(teacher.getFirstName());
        dto.setLastName(teacher.getLastName());
        dto.setFullName(teacher.getFirstName() + " " + teacher.getLastName());
        dto.setEmail(teacher.getEmail());
        dto.setPhone(teacher.getPhone());
        dto.setQualification(teacher.getQualification());
        dto.setClassRoomId(teacher.getClassRoom().getId());
        dto.setClassName(teacher.getClassRoom().getClassName());
        dto.setEducationalDocumentPath(teacher.getEducationalDocumentPath());
        dto.setTrainingLetterPath(teacher.getTrainingLetterPath());
        return dto;
    }
}
