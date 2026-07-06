package com.preschool.management.repository;

import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {
    Optional<Teacher> findTopByOrderByIdDesc();
    Optional<Teacher> findByTeacherCode(String teacherCode);
    Optional<Teacher> findByEmail(String email);
    Optional<Teacher> findByUser(User user);
    Optional<Teacher> findByUser_Username(String username);
    Optional<Teacher> findFirstByClassRoom_IdAndActiveTrueOrderByIdAsc(Long classRoomId);
    boolean existsByEmail(String email);
}
