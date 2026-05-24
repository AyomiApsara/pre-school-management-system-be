package com.preschool.management.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.preschool.management.dto.AiRecognitionResponse;
import com.preschool.management.util.MultipartInputStreamFileResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class AiService {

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

        ResponseEntity<String> response =
                restTemplate.postForEntity(url, requestEntity, String.class);

        return objectMapper.readValue(response.getBody(), AiRecognitionResponse.class);
    }
}