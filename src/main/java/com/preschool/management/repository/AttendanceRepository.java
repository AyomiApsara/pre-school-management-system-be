package com.preschool.management.repository;

import com.preschool.management.entity.Attendance;
import com.preschool.management.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByStudentAndAttendanceDate(Student student, LocalDate attendanceDate);

    List<Attendance> findByAttendanceDateOrderByAttendanceTimeDesc(LocalDate attendanceDate);

    List<Attendance> findByStudent_StudentCodeOrderByAttendanceDateDescAttendanceTimeDesc(String studentCode);

    List<Attendance> findAllByOrderByAttendanceDateDescAttendanceTimeDesc();

    List<Attendance> findByStudent_ClassRoom_ClassNameOrderByAttendanceDateDescAttendanceTimeDesc(String className);

    List<Attendance> findByStudent_ClassRoom_ClassNameAndAttendanceDateOrderByAttendanceTimeDesc(
            String className,
            LocalDate attendanceDate
    );

        List<Attendance> findByStudent_ClassRoom_IdOrderByAttendanceDateDescAttendanceTimeDesc(Long classRoomId);

        List<Attendance> findByStudent_ClassRoom_IdAndAttendanceDateOrderByAttendanceTimeDesc(
            Long classRoomId,
            LocalDate attendanceDate
        );
}