package com.preschool.management.service;

import com.preschool.management.dto.EmergencyContactRequest;
import com.preschool.management.dto.GuardianRequest;
import com.preschool.management.dto.MedicalInfoRequest;
import com.preschool.management.dto.StudentRegistrationRequest;
import com.preschool.management.dto.StudentRegistrationResponse;
import com.preschool.management.entity.AcademicYear;
import com.preschool.management.entity.ClassRoom;
import com.preschool.management.entity.EmergencyContact;
import com.preschool.management.entity.Guardian;
import com.preschool.management.entity.MedicalInfo;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.User;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.AcademicYearRepository;
import com.preschool.management.repository.ClassRoomRepository;
import com.preschool.management.repository.EmergencyContactRepository;
import com.preschool.management.repository.GuardianRepository;
import com.preschool.management.repository.MedicalInfoRepository;
import com.preschool.management.repository.StudentRepository;
import com.preschool.management.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.List;
import java.util.Comparator;
import java.time.Year;
import java.security.SecureRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final AcademicYearRepository academicYearRepository;
    private final ClassRoomRepository classRoomRepository;
    private final GuardianRepository guardianRepository;
    private final EmergencyContactRepository emergencyContactRepository;
    private final MedicalInfoRepository medicalInfoRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ParentCredentialEmailService parentCredentialEmailService;

    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$%";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public StudentService(
            StudentRepository studentRepository,
            AcademicYearRepository academicYearRepository,
            ClassRoomRepository classRoomRepository,
            GuardianRepository guardianRepository,
            EmergencyContactRepository emergencyContactRepository,
            MedicalInfoRepository medicalInfoRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            ParentCredentialEmailService parentCredentialEmailService
    ) {
        this.studentRepository = studentRepository;
        this.academicYearRepository = academicYearRepository;
        this.classRoomRepository = classRoomRepository;
        this.guardianRepository = guardianRepository;
        this.emergencyContactRepository = emergencyContactRepository;
        this.medicalInfoRepository = medicalInfoRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.parentCredentialEmailService = parentCredentialEmailService;
    }

    @Transactional
    public StudentRegistrationResponse registerStudent(StudentRegistrationRequest request) {
        StudentRegistrationResponse response = new StudentRegistrationResponse();

        AcademicYear academicYear = academicYearRepository
                .findByYearName(request.getAcademicYear())
                .orElseGet(() -> {
                    AcademicYear newAcademicYear = new AcademicYear();
                    newAcademicYear.setYearName(request.getAcademicYear());
                    newAcademicYear.setActive(true);
                    return academicYearRepository.save(newAcademicYear);
                });

        Optional<ClassRoom> classRoomOptional =
                classRoomRepository.findByClassName(request.getClassName());

        if (classRoomOptional.isEmpty()) {
            response.setSuccess(false);
            response.setMessage("Class not found");
            return response;
        }

        String generatedStudentCode = generateNextStudentCode();
        String generatedFormNumber = generateNextFormNumber();

        Student student = new Student();
        student.setStudentCode(generatedStudentCode);
        student.setAcademicYear(academicYear);
        student.setClassRoom(classRoomOptional.get());
        student.setFormNumber(generatedFormNumber);
        student.setAdmissionDate(request.getAdmissionDate());
        student.setFullName(request.getFullName());
        student.setDateOfBirth(request.getDateOfBirth());
        student.setGender(request.getGender());
        student.setReligion(request.getReligion());
        student.setAddress(request.getAddress());
        student.setBestContactNumber(request.getBestContactNumber());
        student.setActive(true);

        Student savedStudent = studentRepository.save(student);

        if (request.getGuardians() != null) {
            for (GuardianRequest guardianRequest : request.getGuardians()) {
                Guardian guardian = new Guardian();
                guardian.setStudent(savedStudent);
                guardian.setGuardianType(guardianRequest.getGuardianType());
                guardian.setFullName(guardianRequest.getFullName());
                guardian.setProfession(guardianRequest.getProfession());
                guardian.setReligion(guardianRequest.getReligion());
                guardian.setDateOfBirth(guardianRequest.getDateOfBirth());
                guardian.setMobileNo(guardianRequest.getMobileNo());
                guardian.setEmail(trimToNull(guardianRequest.getEmail()));
                guardianRepository.save(guardian);
            }
        }

        if (request.getEmergencyContacts() != null) {
            for (EmergencyContactRequest emergencyRequest : request.getEmergencyContacts()) {
                EmergencyContact emergencyContact = new EmergencyContact();
                emergencyContact.setStudent(savedStudent);
                emergencyContact.setFullName(emergencyRequest.getFullName());
                emergencyContact.setMobileNo(emergencyRequest.getMobileNo());
                emergencyContact.setNic(emergencyRequest.getNic());
                emergencyContact.setRelationshipToChild(emergencyRequest.getRelationshipToChild());
                emergencyContactRepository.save(emergencyContact);
            }
        }

        if (request.getMedicalInfo() != null) {
            MedicalInfoRequest medicalRequest = request.getMedicalInfo();

            MedicalInfo medicalInfo = new MedicalInfo();
            medicalInfo.setStudent(savedStudent);
            medicalInfo.setLongTermMedicine(
                    medicalRequest.getLongTermMedicine() != null ? medicalRequest.getLongTermMedicine() : false
            );
            medicalInfo.setLongTermMedicineDetails(medicalRequest.getLongTermMedicineDetails());
            medicalInfo.setHasAllergy(
                    medicalRequest.getHasAllergy() != null ? medicalRequest.getHasAllergy() : false
            );
            medicalInfo.setAllergyDetails(medicalRequest.getAllergyDetails());
            medicalInfo.setHasSpecialNeeds(
                    medicalRequest.getHasSpecialNeeds() != null ? medicalRequest.getHasSpecialNeeds() : false
            );
            medicalInfo.setSpecialNeedsDetails(medicalRequest.getSpecialNeedsDetails());

            medicalInfoRepository.save(medicalInfo);
        }

        ParentAccountResult parentAccountResult = createParentLoginAccount(savedStudent, request);

        response.setStudentId(savedStudent.getId());
        response.setStudentCode(savedStudent.getStudentCode());
        response.setParentUsername(parentAccountResult.username());
        response.setEmailSent(parentAccountResult.emailSent());
        response.setEmailStatusMessage(parentAccountResult.emailStatusMessage());
        response.setFormNumber(savedStudent.getFormNumber());
        response.setFullName(savedStudent.getFullName());
        response.setAcademicYear(savedStudent.getAcademicYear().getYearName());
        response.setClassName(savedStudent.getClassRoom().getClassName());
        response.setSuccess(true);
        response.setMessage(parentAccountResult.emailSent()
            ? "Student registered successfully. Parent login credential email sent."
            : "Student registered successfully. Parent account created, but credential email was not sent.");

        return response;
    }

    private String generateNextStudentCode() {
        Optional<Student> lastStudent = studentRepository.findTopByOrderByIdDesc();

        if (lastStudent.isEmpty()) {
            return "S0001";
        }

        String lastCode = lastStudent.get().getStudentCode();
        int number = Integer.parseInt(lastCode.substring(1));
        int nextNumber = number + 1;

        return String.format("S%04d", nextNumber);
    }

    public String getNextFormNumber() {
        return generateNextFormNumber();
    }

    public String getNextStudentCode() {
        return generateNextStudentCode();
    }

    public List<String> getAcademicYearOptions() {
        List<AcademicYear> years = academicYearRepository.findAll();

        if (years.isEmpty()) {
            AcademicYear currentYear = new AcademicYear();
            currentYear.setYearName(String.valueOf(Year.now().getValue()));
            currentYear.setActive(true);
            years = List.of(academicYearRepository.save(currentYear));
        }

        return years.stream()
                .map(AcademicYear::getYearName)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private String generateNextFormNumber() {
        int highestFormNumber = studentRepository.findAll().stream()
                .map(Student::getFormNumber)
                .filter(formNumber -> formNumber != null && !formNumber.isBlank())
                .mapToInt(this::extractFormNumberSequence)
                .max()
                .orElse(0);

        return String.format("F%03d", highestFormNumber + 1);
    }

    private int extractFormNumberSequence(String formNumber) {
        Pattern pattern = Pattern.compile("^(?:[A-Za-z]*)(\\d+)$");
        Matcher matcher = pattern.matcher(formNumber.trim());

        if (!matcher.matches()) {
            return 0;
        }

        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private ParentAccountResult createParentLoginAccount(Student student, StudentRegistrationRequest request) {
        String username = student.getStudentCode();

        if (userRepository.existsByUsername(username)) {
            throw new IllegalStateException("Parent username already exists for student code: " + username);
        }

        String temporaryPassword = generateTemporaryPassword(12);
        String parentEmail = extractParentEmail(request);

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(temporaryPassword));
        user.setEmail(parentEmail);
        user.setRole(Role.PARENT);
        user.setStudent(student);
        user.setActive(true);
        user.setFirstLoginRequired(true);

        userRepository.save(user);

        ParentCredentialEmailService.EmailSendResult emailSendResult = parentCredentialEmailService.sendParentCredentials(
                parentEmail,
                student.getFullName(),
                username,
                temporaryPassword
        );

        return new ParentAccountResult(username, emailSendResult.sent(), emailSendResult.message());
    }

    private String extractParentEmail(StudentRegistrationRequest request) {
        if (request.getGuardians() == null) {
            return null;
        }

        for (GuardianRequest guardianRequest : request.getGuardians()) {
            String normalizedEmail = trimToNull(guardianRequest.getEmail());

            if (normalizedEmail != null) {
                return normalizedEmail;
            }
        }

        return null;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String generateTemporaryPassword(int length) {
        StringBuilder password = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            int index = SECURE_RANDOM.nextInt(TEMP_PASSWORD_CHARS.length());
            password.append(TEMP_PASSWORD_CHARS.charAt(index));
        }

        return password.toString();
    }

    private record ParentAccountResult(String username, boolean emailSent, String emailStatusMessage) {
    }
}