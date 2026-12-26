package com.medicare.dto;

import java.time.LocalDateTime;

public class PrescriptionResponse {
    private final Long id;
    private final Long consultationId;
    private final Long patientId;
    private final Long doctorId;
    private final String medicineName;
    private final String dosage;
    private final Integer durationDays;
    private final String instructions;
    private final LocalDateTime createdAt;
    public PrescriptionResponse(Long id, Long consultationId, Long patientId, Long doctorId,
            String medicineName, String dosage, Integer durationDays, String instructions,
            LocalDateTime createdAt) {
        this.id = id; this.consultationId = consultationId; this.patientId = patientId;
        this.doctorId = doctorId; this.medicineName = medicineName; this.dosage = dosage;
        this.durationDays = durationDays; this.instructions = instructions; this.createdAt = createdAt;
    }
    public Long getId() { return id; }
    public Long getConsultationId() { return consultationId; }
    public Long getPatientId() { return patientId; }
    public Long getDoctorId() { return doctorId; }
    public String getMedicineName() { return medicineName; }
    public String getDosage() { return dosage; }
    public Integer getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
