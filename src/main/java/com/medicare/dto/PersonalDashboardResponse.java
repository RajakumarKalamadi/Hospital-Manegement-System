package com.medicare.dto;

import java.util.List;

public record PersonalDashboardResponse(long totalAppointments, long upcomingAppointments,
        long completedAppointments, List<AppointmentResponse> upcoming) { }
