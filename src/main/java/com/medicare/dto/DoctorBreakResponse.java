
package com.medicare.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public class DoctorBreakResponse {

    private Long id;
    private Long doctorId;
    private String doctorName;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private String reason;

    public DoctorBreakResponse(
            Long id,
            Long doctorId,
            String doctorName,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            String reason) {

        this.id = id;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reason = reason;
    }

    public Long getId() { return id; }
    public Long getDoctorId() { return doctorId; }
    public String getDoctorName() { return doctorName; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getReason() { return reason; }
}
