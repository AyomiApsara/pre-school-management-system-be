package com.preschool.management.repository;

import com.preschool.management.entity.Appointment;
import com.preschool.management.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findAllByOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc();

    List<Appointment> findAllByRequester_IdOrRecipient_IdOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc(
            Long requesterId,
            Long recipientId
    );

    long countByStatusIn(List<AppointmentStatus> statuses);

    List<Appointment> findAllByAppointmentDateOrderByAppointmentTimeAsc(LocalDate appointmentDate);
}
