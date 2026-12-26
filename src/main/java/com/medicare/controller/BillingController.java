package com.medicare.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.medicare.dto.InvoiceResponse;
import com.medicare.dto.PaymentRequest;
import com.medicare.dto.PaymentResponse;
import com.medicare.service.AccountAccessService;
import com.medicare.service.BillingService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/billing")
public class BillingController {
    private final BillingService billingService;
    private final AccountAccessService accountAccessService;
    public BillingController(BillingService billingService, AccountAccessService accountAccessService) {
        this.billingService = billingService;
        this.accountAccessService = accountAccessService;
    }

    @PostMapping("/appointments/{appointmentId}/invoice")
    public ResponseEntity<InvoiceResponse> createInvoice(@PathVariable Long appointmentId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(billingService.createForCompletedAppointment(appointmentId));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<InvoiceResponse>> getPatientInvoices(Authentication authentication,
            @PathVariable Long patientId) {
        accountAccessService.assertPatientAccess(patientId, authentication);
        return ResponseEntity.ok(billingService.getPatientInvoices(patientId));
    }

    @GetMapping("/invoices")
    public ResponseEntity<List<InvoiceResponse>> getAllInvoices() {
        return ResponseEntity.ok(billingService.getAllInvoices());
    }

    @GetMapping("/invoices/{invoiceId}")
    public ResponseEntity<InvoiceResponse> getInvoice(Authentication authentication,
            @PathVariable Long invoiceId) {
        accountAccessService.assertAppointmentParticipantAccess(
                billingService.getAppointmentId(invoiceId), authentication);
        return ResponseEntity.ok(billingService.getInvoice(invoiceId));
    }

    @PostMapping("/invoices/{invoiceId}/payments")
    public ResponseEntity<PaymentResponse> recordPayment(@PathVariable Long invoiceId,
            @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(billingService.recordManualPayment(invoiceId, request));
    }

    @GetMapping("/invoices/{invoiceId}/payments")
    public ResponseEntity<List<PaymentResponse>> getPayments(Authentication authentication,
            @PathVariable Long invoiceId) {
        accountAccessService.assertAppointmentParticipantAccess(
                billingService.getAppointmentId(invoiceId), authentication);
        return ResponseEntity.ok(billingService.getInvoicePayments(invoiceId));
    }
}
