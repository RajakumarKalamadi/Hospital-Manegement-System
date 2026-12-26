
package com.medicare.controller;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import com.medicare.dto.AppointmentRequest;
import com.medicare.dto.AppointmentResponse;
import com.medicare.service.AppointmentService;

import com.medicare.dto.AppointmentStatusRequest;
import com.medicare.entity.AppointmentStatus;
import com.medicare.dto.RescheduleAppointmentRequest;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.security.core.Authentication;
import com.medicare.service.AccountAccessService;

// import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AccountAccessService accountAccessService;

    public AppointmentController(AppointmentService appointmentService,
            AccountAccessService accountAccessService) {
        this.appointmentService = appointmentService;
        this.accountAccessService = accountAccessService;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> bookAppointment(
            Authentication authentication,
            @Valid @RequestBody AppointmentRequest request) {

        accountAccessService.assertPatientAccess(request.getPatientId(), authentication);

        AppointmentResponse response =
                appointmentService.bookAppointment(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{appointmentId}/status")
    public ResponseEntity<AppointmentResponse> updateAppointmentStatus(
            Authentication authentication,
            @PathVariable Long appointmentId,
            @Valid @RequestBody AppointmentStatusRequest request) {

        accountAccessService.assertAppointmentDoctorAccess(appointmentId, authentication);

        AppointmentResponse response =
                appointmentService.updateAppointmentStatus(
                        appointmentId,
                        request.getStatus());

        return ResponseEntity.ok(response);
    }
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<AppointmentResponse>> getPatientAppointments(
            Authentication authentication,
            @PathVariable Long patientId) {

        accountAccessService.assertPatientAccess(patientId, authentication);

        List<AppointmentResponse> appointments =
                appointmentService.getPatientAppointments(patientId);

        return ResponseEntity.ok(appointments);
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<AppointmentResponse>> getDoctorAppointments(
            Authentication authentication,
            @PathVariable Long doctorId) {

        accountAccessService.assertDoctorAccess(doctorId, authentication);

        List<AppointmentResponse> appointments =
                appointmentService.getDoctorAppointments(doctorId);

        return ResponseEntity.ok(appointments);
    }

        @GetMapping("/{appointmentId}")
    public ResponseEntity<AppointmentResponse> getAppointmentById(
            Authentication authentication,
            @PathVariable Long appointmentId) {

        accountAccessService.assertAppointmentParticipantAccess(appointmentId, authentication);

        AppointmentResponse response =
                appointmentService.getAppointmentById(appointmentId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<AppointmentResponse>> getAppointmentsByStatus(
            @PathVariable AppointmentStatus status) {

        List<AppointmentResponse> appointments =
                appointmentService.getAppointmentsByStatus(status);

        return ResponseEntity.ok(appointments);
    }

    @GetMapping("/date/{date}")
    public ResponseEntity<List<AppointmentResponse>> getAppointmentsByDate(
            @PathVariable
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        List<AppointmentResponse> appointments =
                appointmentService.getAppointmentsByDate(date);

        return ResponseEntity.ok(appointments);
    }

    @GetMapping("/doctor/{doctorId}/date/{date}")
    public ResponseEntity<List<AppointmentResponse>> getDoctorAppointmentsByDate(
            Authentication authentication,
            @PathVariable Long doctorId,
            @PathVariable
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        accountAccessService.assertDoctorAccess(doctorId, authentication);
        List<AppointmentResponse> appointments =
                appointmentService.getDoctorAppointmentsByDate(
                        doctorId, date);

        return ResponseEntity.ok(appointments);
    }

    @PutMapping("/{appointmentId}/reschedule")
        public ResponseEntity<AppointmentResponse> rescheduleAppointment(
                Authentication authentication,
                @PathVariable Long appointmentId,
                @Valid @RequestBody RescheduleAppointmentRequest request) {

                accountAccessService.assertAppointmentParticipantAccess(appointmentId, authentication);

                AppointmentResponse response =
                        appointmentService.rescheduleAppointment(
                                appointmentId,
                                request.getAppointmentDateTime());

                return ResponseEntity.ok(response);
        }

        @PutMapping("/{appointmentId}/cancel")
        public ResponseEntity<AppointmentResponse> cancelAppointment(
                Authentication authentication,
                @PathVariable Long appointmentId) {

        accountAccessService.assertAppointmentPatientAccess(appointmentId, authentication);

        AppointmentResponse response =
                appointmentService.updateAppointmentStatus(
                        appointmentId,
                        AppointmentStatus.CANCELLED);

        return ResponseEntity.ok(response);
        }
}
