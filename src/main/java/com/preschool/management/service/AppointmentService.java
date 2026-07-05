package com.preschool.management.service;

import com.preschool.management.dto.AppointmentRecipientResponse;
import com.preschool.management.dto.AppointmentRequest;
import com.preschool.management.dto.AppointmentResponse;
import com.preschool.management.dto.AppointmentStatusRequest;
import com.preschool.management.entity.Appointment;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import com.preschool.management.enums.AppointmentStatus;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.AppointmentRepository;
import com.preschool.management.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    public AppointmentService(AppointmentRepository appointmentRepository, UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AppointmentResponse createAppointment(String username, AppointmentRequest request) {
        User requester = resolveUser(username);
        validateCreateRequest(request);

        Role recipientRole = parseRole(request.getRecipientRole());
        if (!isAllowedRecipientRole(requester.getRole(), recipientRole)) {
            throw new AccessDeniedException("This recipient type is not allowed for your role");
        }

        User recipient = userRepository.findById(request.getRecipientUserId())
                .orElseThrow(() -> new IllegalArgumentException("Recipient user not found"));

        if (!Boolean.TRUE.equals(recipient.getActive())) {
            throw new IllegalArgumentException("Recipient user is inactive");
        }

        if (recipient.getRole() != recipientRole) {
            throw new IllegalArgumentException("Recipient user does not match selected role");
        }

        if (recipient.getId().equals(requester.getId())) {
            throw new IllegalArgumentException("Requester and recipient cannot be the same user");
        }

        Appointment appointment = new Appointment();
        appointment.setTitle(trimToNull(request.getTitle()));
        appointment.setDescription(trimToNull(request.getDescription()));
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setRequester(requester);
        appointment.setRecipient(recipient);
        appointment.setRequesterRole(requester.getRole());
        appointment.setRecipientRole(recipient.getRole());
        appointment.setStatus(AppointmentStatus.PENDING);

        return mapToResponse(appointmentRepository.save(appointment), requester);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointments(String username) {
        User user = resolveUser(username);
        List<Appointment> appointments = user.getRole() == Role.ADMIN
                ? appointmentRepository.findAllByOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc()
                : appointmentRepository.findAllByRequester_IdOrRecipient_IdOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc(
                        user.getId(),
                        user.getId()
                );

        return appointments.stream().map(appointment -> mapToResponse(appointment, user)).toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointment(String username, Long appointmentId) {
        User user = resolveUser(username);
        Appointment appointment = resolveAppointment(appointmentId);
        requireCanView(user, appointment);
        return mapToResponse(appointment, user);
    }

    @Transactional
    public AppointmentResponse updateAppointmentStatus(String username, Long appointmentId, AppointmentStatusRequest request) {
        User user = resolveUser(username);
        Appointment appointment = resolveAppointment(appointmentId);
        requireRecipient(user, appointment);

        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }

        AppointmentStatus status = parseStatus(request.getStatus());
        if (status == AppointmentStatus.PENDING) {
            throw new IllegalArgumentException("Status cannot be changed back to pending");
        }

        appointment.setStatus(status);
        appointment.setResponseMessage(trimToNull(request.getResponseMessage()));

        if (status == AppointmentStatus.RESCHEDULED) {
            if (request.getAppointmentDate() != null) {
                appointment.setAppointmentDate(request.getAppointmentDate());
            }
            if (request.getAppointmentTime() != null) {
                appointment.setAppointmentTime(request.getAppointmentTime());
            }
        }

        return mapToResponse(appointmentRepository.save(appointment), user);
    }

    @Transactional
    public void deleteAppointment(String username, Long appointmentId) {
        User user = resolveUser(username);
        Appointment appointment = resolveAppointment(appointmentId);
        requireCanDelete(user, appointment);
        appointmentRepository.delete(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentRecipientResponse> getRecipients(String username, String roleValue) {
        User user = resolveUser(username);
        Role role = parseRole(roleValue);

        if (!isAllowedRecipientRole(user.getRole(), role)) {
            throw new AccessDeniedException("This recipient type is not allowed for your role");
        }

        return userRepository.findAllByRoleAndActiveTrueOrderByUsernameAsc(role).stream()
                .filter(recipient -> !recipient.getId().equals(user.getId()))
                .map(this::mapToRecipientResponse)
                .sorted(Comparator.comparing(AppointmentRecipientResponse::getDisplayName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private User resolveUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private Appointment resolveAppointment(Long appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
    }

    private void validateCreateRequest(AppointmentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
        if (request.getAppointmentDate() == null) {
            throw new IllegalArgumentException("Appointment date is required");
        }
        if (request.getAppointmentTime() == null) {
            throw new IllegalArgumentException("Appointment time is required");
        }
        if (request.getRecipientUserId() == null) {
            throw new IllegalArgumentException("Recipient user is required");
        }
        if (request.getRecipientRole() == null || request.getRecipientRole().isBlank()) {
            throw new IllegalArgumentException("Recipient role is required");
        }
    }

    private void requireCanView(User user, Appointment appointment) {
        if (user.getRole() == Role.ADMIN
                || appointment.getRequester().getId().equals(user.getId())
                || appointment.getRecipient().getId().equals(user.getId())) {
            return;
        }

        throw new AccessDeniedException("You are not allowed to access this appointment");
    }

    private void requireRecipient(User user, Appointment appointment) {
        if (appointment.getRecipient().getId().equals(user.getId())) {
            return;
        }

        throw new AccessDeniedException("Only the appointment recipient can update the status");
    }

    private void requireCanDelete(User user, Appointment appointment) {
        if (canDeleteAppointment(user, appointment)) {
            return;
        }

        throw new AccessDeniedException("Recipients cannot delete appointments");
    }

    private boolean isAllowedRecipientRole(Role requesterRole, Role recipientRole) {
        return switch (requesterRole) {
            case PARENT -> recipientRole == Role.TEACHER || recipientRole == Role.ADMIN;
            case TEACHER -> recipientRole == Role.PARENT || recipientRole == Role.ADMIN;
            case ADMIN -> recipientRole == Role.PARENT || recipientRole == Role.TEACHER;
        };
    }

    private Role parseRole(String value) {
        try {
            return Role.valueOf(value.trim().toUpperCase(Locale.ENGLISH));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid role");
        }
    }

    private AppointmentStatus parseStatus(String value) {
        try {
            return AppointmentStatus.valueOf(value.trim().toUpperCase(Locale.ENGLISH));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid appointment status");
        }
    }

    private AppointmentResponse mapToResponse(Appointment appointment, User currentUser) {
        AppointmentResponse response = new AppointmentResponse();
        response.setId(appointment.getId());
        response.setTitle(appointment.getTitle());
        response.setDescription(appointment.getDescription());
        response.setAppointmentDate(appointment.getAppointmentDate());
        response.setAppointmentTime(appointment.getAppointmentTime());
        response.setRequesterUserId(appointment.getRequester().getId());
        response.setRecipientUserId(appointment.getRecipient().getId());
        response.setRequesterName(buildDisplayName(appointment.getRequester()));
        response.setRecipientName(buildDisplayName(appointment.getRecipient()));
        response.setRequesterRole(appointment.getRequesterRole().name());
        response.setRecipientRole(appointment.getRecipientRole().name());
        response.setStatus(appointment.getStatus().name());
        response.setResponseMessage(appointment.getResponseMessage());
        response.setCanRespond(appointment.getRecipient().getId().equals(currentUser.getId()));
        response.setCanDelete(canDeleteAppointment(currentUser, appointment));
        response.setViewerRelation(resolveViewerRelation(currentUser, appointment));
        response.setCreatedAt(appointment.getCreatedAt());
        response.setUpdatedAt(appointment.getUpdatedAt());
        return response;
    }

    private boolean canDeleteAppointment(User user, Appointment appointment) {
        boolean isRequester = appointment.getRequester().getId().equals(user.getId());
        boolean isRecipient = appointment.getRecipient().getId().equals(user.getId());
        return !isRecipient && (isRequester || user.getRole() == Role.ADMIN);
    }

    private String resolveViewerRelation(User user, Appointment appointment) {
        if (appointment.getRequester().getId().equals(user.getId())) {
            return "REQUESTER";
        }

        if (appointment.getRecipient().getId().equals(user.getId())) {
            return "RECIPIENT";
        }

        if (user.getRole() == Role.ADMIN) {
            return "ADMIN";
        }

        return "VIEWER";
    }

    private AppointmentRecipientResponse mapToRecipientResponse(User user) {
        return new AppointmentRecipientResponse(
                user.getId(),
                user.getUsername(),
                buildDisplayName(user),
                user.getRole().name()
        );
    }

    private String buildDisplayName(User user) {
        if (user.getRole() == Role.TEACHER && user.getTeacher() != null) {
            Teacher teacher = user.getTeacher();
            return (teacher.getFirstName() + " " + teacher.getLastName()).trim();
        }

        if (user.getRole() == Role.PARENT && user.getStudent() != null) {
            Student student = user.getStudent();
            return "Parent of " + student.getFullName();
        }

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            return user.getUsername() + " (" + user.getEmail() + ")";
        }

        return user.getUsername();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
