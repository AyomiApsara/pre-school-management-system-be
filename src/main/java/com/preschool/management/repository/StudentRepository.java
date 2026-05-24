package com.preschool.management.repository;

import com.preschool.management.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findTopByOrderByIdDesc();
    Optional<Student> findByStudentCode(String studentCode);
    boolean existsByStudentCode(String studentCode);
    List<Student> findAllByClassRoom_IdOrderByFullNameAsc(Long classRoomId);
}