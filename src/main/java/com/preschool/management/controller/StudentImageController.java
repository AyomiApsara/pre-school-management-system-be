package com.preschool.management.controller;

import com.preschool.management.dto.StudentImageUploadResponse;
import com.preschool.management.service.StudentImageService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



@RestController
@RequestMapping("/students")
@CrossOrigin(origins = "http://localhost:5173")
public class StudentImageController {

    private static final Logger log = LoggerFactory.getLogger(StudentImageController.class);

    private final StudentImageService studentImageService;

    public StudentImageController(StudentImageService studentImageService) {
        this.studentImageService = studentImageService;
    }

    @PostMapping(value = "/{studentId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StudentImageUploadResponse uploadStudentImages(
            @PathVariable Long studentId,
            @RequestParam("frontImage") MultipartFile frontImage,
            @RequestParam("leftImage") MultipartFile leftImage,
            @RequestParam("rightImage") MultipartFile rightImage
    ) {
        try {
            return studentImageService.uploadStudentImages(studentId, frontImage, leftImage, rightImage);
        } catch (Exception e) {
            log.error("Error uploading images for studentId={}", studentId, e);
            StudentImageUploadResponse resp = new StudentImageUploadResponse();
            resp.setSuccess(false);
            String type = e.getClass() != null ? e.getClass().getSimpleName() : "Exception";
            String msg = e.getMessage() != null ? e.getMessage() : "(no message)";
            resp.setMessage("Internal Server Error: " + type + ": " + msg);
            return resp;
        }
    }
}