package com.preschool.management.repository;

import com.preschool.management.entity.MedicalInfo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalInfoRepository extends JpaRepository<MedicalInfo, Long> {
}