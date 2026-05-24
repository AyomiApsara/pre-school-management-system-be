package com.preschool.management.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "medical_info")
@Getter
@Setter
public class MedicalInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "long_term_medicine", nullable = false)
    private Boolean longTermMedicine = false;

    @Column(name = "long_term_medicine_details", columnDefinition = "TEXT")
    private String longTermMedicineDetails;

    @Column(name = "has_allergy", nullable = false)
    private Boolean hasAllergy = false;

    @Column(name = "allergy_details", columnDefinition = "TEXT")
    private String allergyDetails;

    @Column(name = "has_special_needs", nullable = false)
    private Boolean hasSpecialNeeds = false;

    @Column(name = "special_needs_details", columnDefinition = "TEXT")
    private String specialNeedsDetails;

    @OneToOne
    @JoinColumn(name = "student_id", nullable = false, unique = true)
    private Student student;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        if (this.longTermMedicine == null) {
            this.longTermMedicine = false;
        }
        if (this.hasAllergy == null) {
            this.hasAllergy = false;
        }
        if (this.hasSpecialNeeds == null) {
            this.hasSpecialNeeds = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}