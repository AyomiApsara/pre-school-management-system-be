package com.preschool.management.repository;

import com.preschool.management.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findTopByOrderByIdDesc();
    Optional<Student> findByStudentCode(String studentCode);
    boolean existsByStudentCode(String studentCode);
    long countByAcademicYear_IdAndActiveTrue(Long academicYearId);
    @Query("""
            SELECT COUNT(s)
            FROM Student s
            WHERE s.academicYear.id = :academicYearId
              AND (s.active = true OR s.active IS NULL)
            """)
    long countDashboardStudentsByAcademicYear(@Param("academicYearId") Long academicYearId);
    List<Student> findAllByClassRoom_IdOrderByFullNameAsc(Long classRoomId);
}
