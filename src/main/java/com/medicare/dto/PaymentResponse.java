package com.medicare.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(Long id, Long invoiceId, BigDecimal amount, String method,
        String status, LocalDateTime paidAt) { }
