package com.medicare.dto;

public record AdminDashboardResponse(long users, long patients, long doctors,
        long appointments, long pendingAppointments, long confirmedAppointments,
        long completedAppointments) { }
