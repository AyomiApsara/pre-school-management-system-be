package com.preschool.management.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class ParentCredentialEmailService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ParentCredentialEmailService.class);

    private final JavaMailSender mailSender;
    private final String loginUrl;
    private final String fromAddress;
    private final String smtpHost;

    public ParentCredentialEmailService(
            JavaMailSender mailSender,
            @Value("${app.parent-login-url:http://localhost:5173/login}") String loginUrl,
            @Value("${spring.mail.username:}") String fromAddress,
            @Value("${spring.mail.host:}") String smtpHost
    ) {
        this.mailSender = mailSender;
        this.loginUrl = loginUrl;
        this.fromAddress = fromAddress == null ? "" : fromAddress.trim();
        this.smtpHost = smtpHost == null ? "" : smtpHost.trim();
    }

    public EmailSendResult sendParentCredentials(
            String toEmail,
            String studentFullName,
            String parentUsername,
            String temporaryPassword
    ) {
        if (toEmail == null || toEmail.isBlank()) {
            LOGGER.warn("Cannot send parent credential email because guardian email is missing");
            return new EmailSendResult(false, "Guardian email is missing");
        }

        if (smtpHost.isBlank()) {
            LOGGER.warn("Cannot send parent credential email because SMTP host is not configured");
            return new EmailSendResult(false, "SMTP host is not configured");
        }

        if (fromAddress.isBlank()) {
            LOGGER.warn("Cannot send parent credential email because SMTP username/from address is not configured");
            return new EmailSendResult(false, "SMTP username (sender email) is not configured");
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject("Parent Login Credentials - Preschool Management System");
            message.setText(buildEmailBody(studentFullName, parentUsername, temporaryPassword));
            mailSender.send(message);
            return new EmailSendResult(true, "Credential email sent successfully");
        } catch (Exception ex) {
            LOGGER.warn("Failed to send parent credential email to {}", toEmail, ex);
            return new EmailSendResult(false, "SMTP send failed: " + ex.getMessage());
        }
    }

    public EmailSendResult sendTeacherCredentials(
            String toEmail,
            String teacherFullName,
            String teacherUsername,
            String temporaryPassword
    ) {
        if (toEmail == null || toEmail.isBlank()) {
            LOGGER.warn("Cannot send teacher credential email because teacher email is missing");
            return new EmailSendResult(false, "Teacher email is missing");
        }

        if (smtpHost.isBlank()) {
            LOGGER.warn("Cannot send teacher credential email because SMTP host is not configured");
            return new EmailSendResult(false, "SMTP host is not configured");
        }

        if (fromAddress.isBlank()) {
            LOGGER.warn("Cannot send teacher credential email because SMTP username/from address is not configured");
            return new EmailSendResult(false, "SMTP username (sender email) is not configured");
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject("Teacher Login Credentials - Preschool Management System");
            message.setText(buildTeacherEmailBody(teacherFullName, teacherUsername, temporaryPassword));
            mailSender.send(message);
            return new EmailSendResult(true, "Credential email sent successfully");
        } catch (Exception ex) {
            LOGGER.warn("Failed to send teacher credential email to {}", toEmail, ex);
            return new EmailSendResult(false, "SMTP send failed: " + ex.getMessage());
        }
    }

    public EmailSendResult sendAttendanceNotification(
            String toEmail,
            String studentFullName,
            LocalDate attendanceDate,
            LocalTime markedTime,
            String markedBy
    ) {
        if (toEmail == null || toEmail.isBlank()) {
            LOGGER.warn("Cannot send attendance notification because recipient email is missing");
            return new EmailSendResult(false, "Recipient email is missing");
        }

        String[] recipients = java.util.Arrays.stream(toEmail.split(","))
                .map(String::trim)
                .filter(email -> !email.isBlank())
                .distinct()
                .toArray(String[]::new);

        if (recipients.length == 0) {
            LOGGER.warn("Cannot send attendance notification because recipient email list is empty");
            return new EmailSendResult(false, "Recipient email list is empty");
        }

        if (smtpHost.isBlank()) {
            LOGGER.warn("Cannot send attendance notification because SMTP host is not configured");
            return new EmailSendResult(false, "SMTP host is not configured");
        }

        if (fromAddress.isBlank()) {
            LOGGER.warn("Cannot send attendance notification because SMTP username/from address is not configured");
            return new EmailSendResult(false, "SMTP username (sender email) is not configured");
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(recipients);
            message.setSubject("Attendance Notification");
            message.setText(buildAttendanceNotificationBody(studentFullName, attendanceDate, markedTime, markedBy));
            mailSender.send(message);
            return new EmailSendResult(true, "Attendance notification sent successfully");
        } catch (Exception ex) {
            LOGGER.warn("Failed to send attendance notification to {}", toEmail, ex);
            return new EmailSendResult(false, "SMTP send failed: " + ex.getMessage());
        }
    }

    private String buildEmailBody(String studentFullName, String parentUsername, String temporaryPassword) {
        return "Dear Parent,\n\n"
                + "A parent login account has been created for student: " + studentFullName + "\n\n"
                + "Login Link: " + loginUrl + "\n"
                + "Username (Student Code): " + parentUsername + "\n"
                + "Temporary Password: " + temporaryPassword + "\n\n"
                + "Please log in and change your password on first login.\n\n"
                + "Regards,\nPreschool Management Team";
    }

    private String buildTeacherEmailBody(String teacherFullName, String teacherUsername, String temporaryPassword) {
        return "Dear " + teacherFullName + ",\n\n"
                + "Your teacher login account has been created.\n\n"
                + "Login Link: " + loginUrl + "\n"
                + "Username (Teacher Code): " + teacherUsername + "\n"
                + "Temporary Password: " + temporaryPassword + "\n\n"
                + "Please log in and change your password on first login.\n\n"
                + "Regards,\nPreschool Management Team";
    }

        private String buildAttendanceNotificationBody(
            String studentFullName,
            LocalDate attendanceDate,
            LocalTime markedTime,
            String markedBy
        ) {
        return "Dear Parent,\n\n"
            + "Your child " + studentFullName + " was marked PRESENT on " + attendanceDate + " at " + markedTime + ".\n"
            + "Marked By: " + markedBy + "\n\n"
            + "Regards,\nPreschool Management Team";
        }

    public record EmailSendResult(boolean sent, String message) {
    }
}
