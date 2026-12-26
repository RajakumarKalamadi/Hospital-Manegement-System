package com.medicare.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.medicare.dto.InvoiceResponse;
import com.medicare.dto.PaymentRequest;
import com.medicare.dto.PaymentResponse;
import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;
import com.medicare.entity.Invoice;
import com.medicare.entity.InvoiceStatus;
import com.medicare.entity.Payment;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.AppointmentRepository;
import com.medicare.repository.InvoiceRepository;
import com.medicare.repository.PaymentRepository;

@Service
public class BillingService {
    private final AppointmentRepository appointmentRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final String currency;

    public BillingService(AppointmentRepository appointmentRepository, InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            @Value("${medicare.billing.currency:INR}") String currency) {
        this.appointmentRepository = appointmentRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new IllegalStateException("Billing currency must be a three-letter uppercase code");
        }
        this.currency = currency;
    }

    @Transactional
    public InvoiceResponse createForCompletedAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("Invoice can be generated only for a completed appointment");
        }
        var existing = invoiceRepository.findByAppointmentId(appointmentId);
        if (existing.isPresent()) return toInvoiceResponse(existing.get());
        Double fee = appointment.getDoctor().getConsultationFee();
        if (fee == null || fee < 0) throw new IllegalStateException("Doctor consultation fee is unavailable");
        Invoice invoice = new Invoice();
        invoice.setAppointment(appointment);
        invoice.setAmount(BigDecimal.valueOf(fee).setScale(2, java.math.RoundingMode.HALF_UP));
        invoice.setCurrency(currency);
        return toInvoiceResponse(invoiceRepository.save(invoice));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getPatientInvoices(Long patientId) {
        return invoiceRepository.findByAppointmentPatientIdOrderByCreatedAtDesc(patientId)
                .stream().map(this::toInvoiceResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {
        return invoiceRepository.findAll().stream().map(this::toInvoiceResponse).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Long invoiceId) {
        return invoiceRepository.findById(invoiceId).map(this::toInvoiceResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
    }

    @Transactional(readOnly = true)
    public Long getAppointmentId(Long invoiceId) {
        return invoiceRepository.findById(invoiceId).map(invoice -> invoice.getAppointment().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
    }

    @Transactional
    public PaymentResponse recordManualPayment(Long invoiceId, PaymentRequest request) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new DuplicateResourceException("Invoice is already paid");
        }
        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setAmount(invoice.getAmount());
        payment.setMethod(request.getMethod().trim().toUpperCase());
        invoice.setStatus(InvoiceStatus.PAID);
        invoiceRepository.save(invoice);
        return toPaymentResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getInvoicePayments(Long invoiceId) {
        if (!invoiceRepository.existsById(invoiceId)) throw new ResourceNotFoundException("Invoice not found");
        return paymentRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId)
                .stream().map(this::toPaymentResponse).toList();
    }

    private InvoiceResponse toInvoiceResponse(Invoice invoice) {
        Appointment appointment = invoice.getAppointment();
        return new InvoiceResponse(invoice.getId(), appointment.getId(), appointment.getPatient().getId(),
                appointment.getDoctor().getId(), invoice.getAmount(), invoice.getCurrency(),
                invoice.getStatus().name(), invoice.getCreatedAt());
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getInvoice().getId(), payment.getAmount(),
                payment.getMethod(), payment.getStatus(), payment.getPaidAt());
    }
}
