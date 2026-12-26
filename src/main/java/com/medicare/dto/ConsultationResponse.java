package com.medicare.dto;

import java.time.LocalDateTime;

public class ConsultationResponse {
    private final Long id;
    private final Long appointmentId;
    private final Long patientId;
    private final Long doctorId;
    private final String diagnosis;
    private final String notes;
    private final LocalDateTime consultationDate;
    public ConsultationResponse(Long id, Long appointmentId, Long patientId, Long doctorId,
            String diagnosis, String notes, LocalDateTime consultationDate) {
        this.id = id; this.appointmentId = appointmentId; this.patientId = patientId;
        this.doctorId = doctorId; this.diagnosis = diagnosis; this.notes = notes;
        this.consultationDate = consultationDate;
    }
    public Long getId() { return id; }
    public Long getAppointmentId() { return appointmentId; }
    public Long getPatientId() { return patientId; }
    public Long getDoctorId() { return doctorId; }
    public String getDiagnosis() { return diagnosis; }
    public String getNotes() { return notes; }
    public LocalDateTime getConsultationDate() { return consultationDate; }
}
