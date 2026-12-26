package com.medicare.dto;

import jakarta.validation.constraints.NotNull;

public class DoctorStatusRequest {
    @NotNull(message = "Available status is required")
    private Boolean available;
    public Boolean getAvailable() { return available; }
    public void setAvailable(Boolean available) { this.available = available; }
}
