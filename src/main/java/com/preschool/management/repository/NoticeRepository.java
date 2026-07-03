package com.preschool.management.repository;

import com.preschool.management.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
    List<Notice> findAllByActiveTrueOrderByNoticeDateDescCreatedAtDesc();

    List<Notice> findAllByCreatedBy_UsernameAndActiveTrueOrderByNoticeDateDescCreatedAtDesc(String username);

    List<Notice> findAllByTargetTypeAndActiveTrueOrderByNoticeDateDescCreatedAtDesc(com.preschool.management.enums.NoticeTargetType targetType);

    List<Notice> findAllByTargetTypeAndClassRoom_IdAndActiveTrueOrderByNoticeDateDescCreatedAtDesc(
            com.preschool.management.enums.NoticeTargetType targetType,
            Long classRoomId
    );
}