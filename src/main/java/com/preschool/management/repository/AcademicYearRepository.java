package com.preschool.management.repository;

import com.preschool.management.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    Optional<AcademicYear> findByYearName(String yearName);
    Optional<AcademicYear> findTopByActiveTrueOrderByCreatedAtDesc();
    Optional<AcademicYear> findTopByOrderByCreatedAtDesc();
    List<AcademicYear> findAllByActiveTrueOrderByCreatedAtDesc();
}
