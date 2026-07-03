package com.preschool.management.repository;

import com.preschool.management.entity.DailyTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DailyTaskRepository extends JpaRepository<DailyTask, Long> {
    List<DailyTask> findAllByActiveTrueOrderByTaskDateDescCreatedAtDesc();

    List<DailyTask> findAllByClassRoom_IdAndActiveTrueOrderByTaskDateDescCreatedAtDesc(Long classRoomId);

    Optional<DailyTask> findTopByClassRoom_IdAndActiveTrueOrderByTaskDateDescCreatedAtDesc(Long classRoomId);

    Optional<DailyTask> findByIdAndActiveTrue(Long id);
}