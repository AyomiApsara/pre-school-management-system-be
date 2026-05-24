package com.preschool.management.service;

import com.preschool.management.dto.StudentImageUploadResponse;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.StudentFaceImage;
import com.preschool.management.enums.ImageType;
import com.preschool.management.repository.StudentFaceImageRepository;
import com.preschool.management.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;

@Service
public class StudentImageService {

    private final StudentRepository studentRepository;
    private final StudentFaceImageRepository studentFaceImageRepository;

    public StudentImageService(StudentRepository studentRepository,
                               StudentFaceImageRepository studentFaceImageRepository) {
        this.studentRepository = studentRepository;
        this.studentFaceImageRepository = studentFaceImageRepository;
    }

    @Transactional
    public StudentImageUploadResponse uploadStudentImages(
            Long studentId,
            MultipartFile frontImage,
            MultipartFile leftImage,
            MultipartFile rightImage
    ) throws IOException {

        StudentImageUploadResponse response = new StudentImageUploadResponse();

        Optional<Student> studentOptional = studentRepository.findById(studentId);

        if (studentOptional.isEmpty()) {
            response.setSuccess(false);
            response.setMessage("Student not found");
            return response;
        }

        if (frontImage == null || frontImage.isEmpty()
                || leftImage == null || leftImage.isEmpty()
                || rightImage == null || rightImage.isEmpty()) {
            response.setSuccess(false);
            response.setMessage("All three images are required");
            return response;
        }

        Student student = studentOptional.get();
        String studentCode = student.getStudentCode();

        Path studentFolder = Paths.get("storage", "students", studentCode);
        Files.createDirectories(studentFolder);

        String frontPath = saveImage(student, frontImage, ImageType.FRONT, studentFolder.resolve("front.jpg"));
        String leftPath = saveImage(student, leftImage, ImageType.LEFT, studentFolder.resolve("left.jpg"));
        String rightPath = saveImage(student, rightImage, ImageType.RIGHT, studentFolder.resolve("right.jpg"));

        response.setStudentId(student.getId());
        response.setStudentCode(studentCode);
        response.setFrontImagePath(frontPath);
        response.setLeftImagePath(leftPath);
        response.setRightImagePath(rightPath);
        response.setSuccess(true);
        response.setMessage("Student images uploaded successfully");

        return response;
    }

    private String saveImage(Student student,
                             MultipartFile file,
                             ImageType imageType,
                             Path targetPath) throws IOException {

        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        List<StudentFaceImage> existingImages = studentFaceImageRepository.findByStudentId(student.getId());

        for (StudentFaceImage existingImage : existingImages) {
            if (existingImage.getImageType() == imageType) {
                existingImage.setImagePath(targetPath.toString());
                studentFaceImageRepository.save(existingImage);
                return targetPath.toString();
            }
        }

        StudentFaceImage studentFaceImage = new StudentFaceImage();
        studentFaceImage.setStudent(student);
        studentFaceImage.setImageType(imageType);
        studentFaceImage.setImagePath(targetPath.toString());

        studentFaceImageRepository.save(studentFaceImage);

        return targetPath.toString();
    }
}