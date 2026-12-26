
package com.medicare.dto;

import java.time.LocalDate;

public class DoctorResponse {

    private Long id;
    private Long userId;
    private String fullName;
    private String email;
    private Long departmentId;
    private String departmentName;
    private String specialization;
    private String qualification;
    private Integer experienceYears;
    private String bio;
    private Double consultationFee;
    private LocalDate joiningDate;
    private boolean available;

    public DoctorResponse(
            Long id,
            Long userId,
            String fullName,
            String email,
            Long departmentId,
            String departmentName,
            String specialization,
            String qualification,
            Integer experienceYears,
            String bio,
            Double consultationFee,
            LocalDate joiningDate,
            boolean available) {

        this.id = id;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.specialization = specialization;
        this.qualification = qualification;
        this.experienceYears = experienceYears;
        this.bio = bio;
        this.consultationFee = consultationFee;
        this.joiningDate = joiningDate;
        this.available = available;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Long getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public String getSpecialization() { return specialization; }
    public String getQualification() { return qualification; }
    public Integer getExperienceYears() { return experienceYears; }
    public String getBio() { return bio; }
    public Double getConsultationFee() { return consultationFee; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public boolean isAvailable() { return available; }
}
