package com.preschool.management.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.preschool.management.dto.AiRecognitionResponse;
import com.preschool.management.dto.AiRecognitionMatch;
import com.preschool.management.util.MultipartInputStreamFileResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

@Service
public class AiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public AiService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public AiRecognitionResponse recognizeStudent(MultipartFile file) throws IOException {
        String url = "http://127.0.0.1:8000/recognize-and-mark";

        InputStreamResource fileResource =
                new MultipartInputStreamFileResource(file.getInputStream(), file.getOriginalFilename());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> requestEntity =
                new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);

        // Try to parse as an array of matches or a single object
        String respBody = response.getBody();
        if (respBody == null) return null;

        var node = objectMapper.readTree(respBody);
        if (node.isArray()) {
            // Map first element to AiRecognitionResponse for backward compatibility
            if (node.size() > 0) {
                return objectMapper.treeToValue(node.get(0), AiRecognitionResponse.class);
            }
            return null;
        }

        return objectMapper.readValue(respBody, AiRecognitionResponse.class);
    }

    public List<AiRecognitionMatch> recognizeStudents(MultipartFile file) throws IOException {
        // First attempt direct multi-match parsing from recognize-and-mark.
        List<AiRecognitionMatch> directMatches = recognizeStudentsFromMultipartEndpoint(file);

        // If AI returns only one or zero match, try crop-based recognition via imagePath to find additional students.
        if (directMatches.size() > 1) {
            return directMatches;
        }

        List<AiRecognitionMatch> cropMatches = recognizeStudentsFromImagePathCrops(file);
        if (!cropMatches.isEmpty()) {
            return mergeByBestScore(directMatches, cropMatches);
        }

        return directMatches;
    }

    private List<AiRecognitionMatch> recognizeStudentsFromMultipartEndpoint(MultipartFile file) throws IOException {
        String url = "http://127.0.0.1:8000/recognize-and-mark";

        InputStreamResource fileResource =
                new MultipartInputStreamFileResource(file.getInputStream(), file.getOriginalFilename());

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);
        String respBody = response.getBody();
        if (respBody == null) return List.of();

        LOGGER.debug("AI recognize-and-mark response: {}", respBody);
        return parseRecognitionMatches(respBody);
    }

    private List<AiRecognitionMatch> parseRecognitionMatches(String respBody) throws IOException {
        var node = objectMapper.readTree(respBody);
        List<AiRecognitionMatch> matches = new ArrayList<>();

        if (node.isArray()) {
            for (var item : node) {
                matches.add(objectMapper.treeToValue(item, AiRecognitionMatch.class));
            }
            return matches;
        }

        if (node.isObject()) {
            if (node.has("matches") && node.get("matches").isArray()) {
                for (var item : node.get("matches")) {
                    matches.add(objectMapper.treeToValue(item, AiRecognitionMatch.class));
                }
                return matches;
            }

            if (node.has("results") && node.get("results").isArray()) {
                for (var item : node.get("results")) {
                    matches.add(objectMapper.treeToValue(item, AiRecognitionMatch.class));
                }
                return matches;
            }

            if (node.has("predictions") && node.get("predictions").isArray()) {
                for (var item : node.get("predictions")) {
                    matches.add(objectMapper.treeToValue(item, AiRecognitionMatch.class));
                }
                return matches;
            }
        }

        try {
            matches.add(objectMapper.readValue(respBody, AiRecognitionMatch.class));
        } catch (Exception ex) {
            LOGGER.warn("Unable to parse AI response into AiRecognitionMatch: {}", ex.getMessage());
        }
        return matches;
    }

    private List<AiRecognitionMatch> recognizeStudentsFromImagePathCrops(MultipartFile file) throws IOException {
        List<AiRecognitionMatch> found = new ArrayList<>();
        Path scanDir = Path.of("temp", "scans");
        Files.createDirectories(scanDir);

        String baseName = "scan-" + UUID.randomUUID();
        Path originalPath = scanDir.resolve(baseName + "-full.jpg");

        List<Path> tempFiles = new ArrayList<>();
        tempFiles.add(originalPath);

        try {
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, originalPath, StandardCopyOption.REPLACE_EXISTING);
            }

            // Full-frame pass
            var full = recognizeFromImagePath(originalPath.toAbsolutePath().normalize().toString());
            full.ifPresent(found::add);

            // Crop passes: left, center, right and top/bottom halves.
            BufferedImage image = ImageIO.read(originalPath.toFile());
            if (image == null) {
                return found;
            }

            int w = image.getWidth();
            int h = image.getHeight();
            if (w < 4 || h < 4) {
                return found;
            }

            List<BufferedImage> crops = new ArrayList<>();
            crops.add(image.getSubimage(0, 0, w / 2, h));
            crops.add(image.getSubimage(w / 4, 0, w / 2, h));
            crops.add(image.getSubimage(w / 2, 0, w - (w / 2), h));
            crops.add(image.getSubimage(0, 0, w, h / 2));
            crops.add(image.getSubimage(0, h / 2, w, h - (h / 2)));

            int idx = 0;
            for (BufferedImage crop : crops) {
                Path p = scanDir.resolve(baseName + "-crop-" + (idx++) + ".jpg");
                ImageIO.write(crop, "jpg", p.toFile());
                tempFiles.add(p);
                var match = recognizeFromImagePath(p.toAbsolutePath().normalize().toString());
                match.ifPresent(found::add);
            }

            return mergeByBestScore(found, List.of());
        } finally {
            for (Path path : tempFiles) {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ex) {
                    LOGGER.debug("Could not delete temp scan file {}: {}", path, ex.getMessage());
                }
            }
        }
    }

    private java.util.Optional<AiRecognitionMatch> recognizeFromImagePath(String imagePath) {
        try {
            String url = "http://127.0.0.1:8000/recognize";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> payload = new HashMap<>();
            payload.put("imagePath", imagePath);

            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(payload, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity, String.class);
            String body = response.getBody();
            if (body == null || body.isBlank()) {
                return java.util.Optional.empty();
            }

            var node = objectMapper.readTree(body);
            boolean matched = node.path("matched").asBoolean(false);
            String studentCode = node.path("studentCode").asText("");
            if (!matched || studentCode.isBlank()) {
                return java.util.Optional.empty();
            }

            AiRecognitionMatch match = new AiRecognitionMatch();
            match.setRecognized(true);
            match.setStudentId(studentCode);
            match.setScore(node.has("confidence") && !node.get("confidence").isNull() ? node.get("confidence").asDouble() : null);
            match.setAttendance(node.has("attendance") && !node.get("attendance").isNull() ? node.get("attendance").asText() : null);
            return java.util.Optional.of(match);
        } catch (Exception ex) {
            LOGGER.debug("recognize(imagePath) failed for {}: {}", imagePath, ex.getMessage());
            return java.util.Optional.empty();
        }
    }

    private List<AiRecognitionMatch> mergeByBestScore(List<AiRecognitionMatch> first, List<AiRecognitionMatch> second) {
        Map<String, AiRecognitionMatch> byStudent = new LinkedHashMap<>();
        addBestMatches(byStudent, first);
        addBestMatches(byStudent, second);
        return new ArrayList<>(byStudent.values());
    }

    private void addBestMatches(Map<String, AiRecognitionMatch> byStudent, List<AiRecognitionMatch> matches) {
        for (AiRecognitionMatch m : matches) {
            if (m == null || m.getStudentId() == null || m.getStudentId().isBlank()) {
                continue;
            }
            AiRecognitionMatch existing = byStudent.get(m.getStudentId());
            if (existing == null) {
                byStudent.put(m.getStudentId(), m);
                continue;
            }

            Double existingScore = existing.getScore();
            Double newScore = m.getScore();
            if (newScore != null && (existingScore == null || newScore > existingScore)) {
                byStudent.put(m.getStudentId(), m);
            }
        }
    }

    public String enrollStudent(String studentCode, String frontImagePath, String leftImagePath, String rightImagePath) {
        String url = "http://127.0.0.1:8000/enroll-student";

        LOGGER.info(
                "Calling AI enrollment endpoint for studentCode={} with frontImagePath={}, leftImagePath={}, rightImagePath={}",
                studentCode,
                frontImagePath,
                leftImagePath,
                rightImagePath
        );

        ResponseEntity<String> response = postEnrollmentJson(url, studentCode, frontImagePath, leftImagePath, rightImagePath);
        LOGGER.info("AI enrollment endpoint completed for studentCode={} with HTTP status {}", studentCode, response.getStatusCode());
        return response.getBody();
    }

    private ResponseEntity<String> postEnrollmentJson(String url,
                                                     String studentCode,
                                                     String frontImagePath,
                                                     String leftImagePath,
                                                     String rightImagePath) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> payload = new HashMap<>();
        payload.put("studentCode", studentCode);
        payload.put("frontImagePath", frontImagePath);
        payload.put("leftImagePath", leftImagePath);
        payload.put("rightImagePath", rightImagePath);

        HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(payload, headers);
        return restTemplate.postForEntity(url, requestEntity, String.class);
    }
}