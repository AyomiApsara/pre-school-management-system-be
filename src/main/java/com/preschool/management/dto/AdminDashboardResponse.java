package com.preschool.management.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class AdminDashboardResponse {
    private long totalStudentsCurrentYear;
    private long todayPresentCount;
    private long todayAbsentCount;
    private long openAppointmentsCount;
    private double presentPercentage;
    private double absentPercentage;
    private List<TodayAppointmentDTO> todayAppointments = new ArrayList<>();
}
