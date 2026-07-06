package com.preschool.management.repository;

import com.preschool.management.entity.Attendance;
import com.preschool.management.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

        @Query("""
                SELECT COUNT(a)
                FROM Attendance a
                WHERE a.attendanceDate = :attendanceDate
                  AND UPPER(a.status) = UPPER(:status)
                  AND a.student.academicYear.id = :academicYearId
                  AND (a.student.active = true OR a.student.active IS NULL)
                """)
        long countPresentForAcademicYear(
                @Param("attendanceDate") LocalDate attendanceDate,
                @Param("status") String status,
                @Param("academicYearId") Long academicYearId
        );
}
