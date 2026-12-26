package com.medicare.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.medicare.dto.ConsultationRequest;
import com.medicare.dto.ConsultationResponse;
import com.medicare.dto.PrescriptionRequest;
import com.medicare.dto.PrescriptionResponse;
import com.medicare.service.AccountAccessService;
import com.medicare.service.ConsultationService;
import com.medicare.service.PrescriptionService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/consultations")
public class ConsultationController {
    private final ConsultationService consultationService;
    private final PrescriptionService prescriptionService;
    private final AccountAccessService accountAccessService;

    public ConsultationController(ConsultationService consultationService,
            PrescriptionService prescriptionService, AccountAccessService accountAccessService) {
        this.consultationService = consultationService;
        this.prescriptionService = prescriptionService;
        this.accountAccessService = accountAccessService;
    }

    @PostMapping
    public ResponseEntity<ConsultationResponse> create(Authentication authentication,
            @Valid @RequestBody ConsultationRequest request) {
        accountAccessService.assertAppointmentDoctorAccess(request.getAppointmentId(), authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(consultationService.create(request));
    }

    @GetMapping("/appointment/{appointmentId}")
    public ResponseEntity<ConsultationResponse> getByAppointment(Authentication authentication,
            @PathVariable Long appointmentId) {
        accountAccessService.assertAppointmentParticipantAccess(appointmentId, authentication);
        return ResponseEntity.ok(consultationService.getByAppointment(appointmentId));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<ConsultationResponse>> getPatientHistory(Authentication authentication,
            @PathVariable Long patientId) {
        accountAccessService.assertPatientAccess(patientId, authentication);
        return ResponseEntity.ok(consultationService.getPatientHistory(patientId));
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<ConsultationResponse>> getDoctorHistory(Authentication authentication,
            @PathVariable Long doctorId) {
        accountAccessService.assertDoctorAccess(doctorId, authentication);
        return ResponseEntity.ok(consultationService.getDoctorHistory(doctorId));
    }

    @PostMapping("/{consultationId}/prescriptions")
    public ResponseEntity<PrescriptionResponse> createPrescription(Authentication authentication,
            @PathVariable Long consultationId, @Valid @RequestBody PrescriptionRequest request) {
        Long appointmentId = consultationService.getAppointmentId(consultationId);
        accountAccessService.assertAppointmentDoctorAccess(appointmentId, authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(prescriptionService.create(consultationId, request));
    }

    @PutMapping("/{consultationId}/prescriptions/{id}")
    public ResponseEntity<PrescriptionResponse> updatePrescription(Authentication authentication,
            @PathVariable Long consultationId, @PathVariable Long id,
            @Valid @RequestBody PrescriptionRequest request) {
        Long appointmentId = consultationService.getAppointmentId(consultationId);
        accountAccessService.assertAppointmentDoctorAccess(appointmentId, authentication);
        return ResponseEntity.ok(prescriptionService.update(consultationId, id, request));
    }

    @GetMapping("/{consultationId}/prescriptions")
    public ResponseEntity<List<PrescriptionResponse>> getPrescriptions(Authentication authentication,
            @PathVariable Long consultationId) {
        Long appointmentId = consultationService.getAppointmentId(consultationId);
        accountAccessService.assertAppointmentParticipantAccess(appointmentId, authentication);
        return ResponseEntity.ok(prescriptionService.getByConsultation(consultationId));
    }

    @GetMapping("/patient/{patientId}/prescriptions")
    public ResponseEntity<List<PrescriptionResponse>> getPatientPrescriptions(Authentication authentication,
            @PathVariable Long patientId) {
        accountAccessService.assertPatientAccess(patientId, authentication);
        return ResponseEntity.ok(prescriptionService.getPatientHistory(patientId));
    }
}
