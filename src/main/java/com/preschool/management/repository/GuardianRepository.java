package com.preschool.management.repository;

import com.preschool.management.entity.Guardian;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface GuardianRepository extends JpaRepository<Guardian, Long> {
	Optional<Guardian> findFirstByStudent_IdAndEmailIsNotNullOrderByIdAsc(Long studentId);
	List<Guardian> findAllByStudent_IdAndEmailIsNotNullOrderByIdAsc(Long studentId);
}