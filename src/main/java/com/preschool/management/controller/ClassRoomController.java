package com.preschool.management.controller;

import com.preschool.management.entity.ClassRoom;
import com.preschool.management.repository.ClassRoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/classrooms")
public class ClassRoomController {

    private final ClassRoomRepository classRoomRepository;

    public ClassRoomController(ClassRoomRepository classRoomRepository) {
        this.classRoomRepository = classRoomRepository;
    }

    @GetMapping
    public List<ClassRoom> getAllClasses() {
        return classRoomRepository.findAll();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createClass(@RequestBody CreateClassRequest request) {
        String className = request.getClassName() == null ? "" : request.getClassName().trim();

        if (className.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Class name is required."));
        }

        if (classRoomRepository.findByClassName(className).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Class name already exists."));
        }

        ClassRoom classRoom = new ClassRoom();
        classRoom.setClassName(className);

        ClassRoom savedClassRoom = classRoomRepository.save(classRoom);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedClassRoom);
    }

    public static class CreateClassRequest {
        private String className;

        public String getClassName() {
            return className;
        }

        public void setClassName(String className) {
            this.className = className;
        }
    }
}