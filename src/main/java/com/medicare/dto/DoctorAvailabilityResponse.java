
package com.medicare.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public class DoctorAvailabilityResponse {

    private Long id;
    private Long doctorId;
    private String doctorName;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer appointmentDurationMinutes;
    private boolean active;

    public DoctorAvailabilityResponse(
            Long id,
            Long doctorId,
            String doctorName,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            Integer appointmentDurationMinutes,
            boolean active) {

        this.id = id;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.appointmentDurationMinutes = appointmentDurationMinutes;
        this.active = active;
    }

    public Long getId() { return id; }
    public Long getDoctorId() { return doctorId; }
    public String getDoctorName() { return doctorName; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public Integer getAppointmentDurationMinutes() {
        return appointmentDurationMinutes;
    }
    public boolean isActive() { return active; }
}
