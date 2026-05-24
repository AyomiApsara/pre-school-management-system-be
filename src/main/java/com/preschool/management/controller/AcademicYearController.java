package com.preschool.management.controller;

import com.preschool.management.entity.AcademicYear;
import com.preschool.management.repository.AcademicYearRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/academic-years")
public class AcademicYearController {

    private final AcademicYearRepository academicYearRepository;

    public AcademicYearController(AcademicYearRepository academicYearRepository) {
        this.academicYearRepository = academicYearRepository;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<AcademicYear> getAllAcademicYears() {
        return academicYearRepository.findAll();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createAcademicYear(@RequestBody CreateAcademicYearRequest request) {
        String yearName = request.getYearName() == null ? "" : request.getYearName().trim();

        if (yearName.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Academic year is required."));
        }

        if (academicYearRepository.findByYearName(yearName).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Academic year already exists."));
        }

        AcademicYear academicYear = new AcademicYear();
        academicYear.setYearName(yearName);

        AcademicYear savedAcademicYear = academicYearRepository.save(academicYear);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedAcademicYear);
    }

    public static class CreateAcademicYearRequest {
        private String yearName;

        public String getYearName() {
            return yearName;
        }

        public void setYearName(String yearName) {
            this.yearName = yearName;
        }
    }
}