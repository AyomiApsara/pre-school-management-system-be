package com.preschool.management.controller;

import com.preschool.management.dto.DailyTaskResponse;
import com.preschool.management.service.DailyTaskService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/parent/daily-tasks")
public class ParentDailyTaskController {

    private final DailyTaskService dailyTaskService;

    public ParentDailyTaskController(DailyTaskService dailyTaskService) {
        this.dailyTaskService = dailyTaskService;
    }

    @GetMapping
    @PreAuthorize("hasRole('PARENT')")
    public List<DailyTaskResponse> getParentDailyTasks(Authentication authentication) {
        return dailyTaskService.getParentDailyTasks(authentication.getName());
    }

    @GetMapping("/latest")
    @PreAuthorize("hasRole('PARENT')")
    public org.springframework.http.ResponseEntity<?> getLatestParentDailyTask(Authentication authentication) {
        return dailyTaskService.getLatestParentDailyTask(authentication.getName())
                .<org.springframework.http.ResponseEntity<?>>map(org.springframework.http.ResponseEntity::ok)
                .orElseGet(() -> org.springframework.http.ResponseEntity.notFound().build());
    }
}