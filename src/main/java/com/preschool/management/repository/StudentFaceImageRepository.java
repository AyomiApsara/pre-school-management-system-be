package com.preschool.management.repository;

import com.preschool.management.entity.StudentFaceImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentFaceImageRepository extends JpaRepository<StudentFaceImage, Long> {
    List<StudentFaceImage> findByStudentId(Long studentId);
}