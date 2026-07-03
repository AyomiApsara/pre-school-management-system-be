package com.preschool.management.controller;

import com.preschool.management.dto.NoticeResponse;
import com.preschool.management.service.NoticeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/parent/notices")
public class ParentNoticeController {

    private final NoticeService noticeService;

    public ParentNoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    @PreAuthorize("hasRole('PARENT')")
    public List<NoticeResponse> getParentNotices(Authentication authentication) {
        return noticeService.getParentNotices(authentication.getName());
    }

    @GetMapping("/latest")
    @PreAuthorize("hasRole('PARENT')")
    public ResponseEntity<?> getLatestParentNotice(Authentication authentication) {
        return noticeService.getLatestParentNotice(authentication.getName())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}