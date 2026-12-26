package com.medicare.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InvoiceResponse(Long id, Long appointmentId, Long patientId, Long doctorId,
        BigDecimal amount, String currency, String status, LocalDateTime createdAt) { }
