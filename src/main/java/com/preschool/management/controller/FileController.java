package com.preschool.management.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/files")
public class FileController {

    @GetMapping("/students/{studentCode}/{fileName}")
    @PreAuthorize("hasAnyRole('PARENT', 'ADMIN', 'TEACHER')")
    public ResponseEntity<Resource> getStudentFile(@PathVariable String studentCode,
                                                   @PathVariable String fileName) throws Exception {
        if (!studentCode.matches("^[A-Za-z0-9_-]+$") || !fileName.matches("^[A-Za-z0-9._-]+$")) {
            return ResponseEntity.badRequest().build();
        }

        Path basePath = Paths.get("storage", "students", studentCode).toAbsolutePath().normalize();
        Path requestedPath = basePath.resolve(fileName).normalize();

        if (!requestedPath.startsWith(basePath) || !Files.exists(requestedPath) || Files.isDirectory(requestedPath)) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new UrlResource(requestedPath.toUri());
        String contentType = Files.probeContentType(requestedPath);

        return ResponseEntity.ok()
                .contentType(contentType != null ? MediaType.parseMediaType(contentType) : MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + requestedPath.getFileName() + "\"")
                .body(resource);
    }
}