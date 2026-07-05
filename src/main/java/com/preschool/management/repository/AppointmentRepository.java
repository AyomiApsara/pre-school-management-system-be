package com.preschool.management.repository;

import com.preschool.management.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findAllByOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc();

    List<Appointment> findAllByRequester_IdOrRecipient_IdOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc(
            Long requesterId,
            Long recipientId
    );
}
