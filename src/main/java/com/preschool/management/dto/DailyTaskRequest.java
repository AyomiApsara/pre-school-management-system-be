package com.preschool.management.dto;

import java.time.LocalDate;

public class DailyTaskRequest {
    private String title;
    private String description;
    private String homework;
    private String requiredItemsForNextDay;
    private String teacherInstructions;
    private LocalDate taskDate;
    private Long classId;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getHomework() {
        return homework;
    }

    public void setHomework(String homework) {
        this.homework = homework;
    }

    public String getRequiredItemsForNextDay() {
        return requiredItemsForNextDay;
    }

    public void setRequiredItemsForNextDay(String requiredItemsForNextDay) {
        this.requiredItemsForNextDay = requiredItemsForNextDay;
    }

    public String getTeacherInstructions() {
        return teacherInstructions;
    }

    public void setTeacherInstructions(String teacherInstructions) {
        this.teacherInstructions = teacherInstructions;
    }

    public LocalDate getTaskDate() {
        return taskDate;
    }

    public void setTaskDate(LocalDate taskDate) {
        this.taskDate = taskDate;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }
}