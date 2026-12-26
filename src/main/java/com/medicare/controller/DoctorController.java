
package com.medicare.controller;

import com.medicare.dto.DoctorRequest;
import com.medicare.dto.DoctorOnboardingRequest;
import com.medicare.dto.DoctorResponse;
import com.medicare.dto.DoctorStatusRequest;
import com.medicare.service.DoctorService;
import com.medicare.service.DoctorOnboardingService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import com.medicare.service.AccountAccessService;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final DoctorOnboardingService doctorOnboardingService;
    private final AccountAccessService accountAccessService;

    public DoctorController(DoctorService doctorService, DoctorOnboardingService doctorOnboardingService,
            AccountAccessService accountAccessService) {
        this.doctorService = doctorService;
        this.doctorOnboardingService = doctorOnboardingService;
        this.accountAccessService = accountAccessService;
    }

    @PostMapping("/onboard")
    public ResponseEntity<DoctorResponse> onboardDoctor(
            @Valid @RequestBody DoctorOnboardingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorOnboardingService.onboard(request));
    }

    // Create doctor profile
    @PostMapping
    public ResponseEntity<DoctorResponse> createDoctor(
            @Valid @RequestBody DoctorRequest request) {

        DoctorResponse response = doctorService.createDoctor(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all doctors
    @GetMapping
    public ResponseEntity<List<DoctorResponse>> getAllDoctors() {

        return ResponseEntity.ok(doctorService.getAllDoctors());
    }

    // Get doctor by ID
    @GetMapping("/{id}")
    public ResponseEntity<DoctorResponse> getDoctorById(
            @PathVariable Long id) {

        return ResponseEntity.ok(doctorService.getDoctorById(id));
    }

    // Get doctor by user ID
    @GetMapping("/user/{userId}")
    public ResponseEntity<DoctorResponse> getDoctorByUserId(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                doctorService.getDoctorByUserId(userId)
        );
    }

    // Search doctors by specialization
    @GetMapping("/search")
    public ResponseEntity<List<DoctorResponse>> searchDoctors(
            @RequestParam String specialization) {

        return ResponseEntity.ok(
                doctorService.searchDoctorsBySpecialization(specialization)
        );
    }

    // Update doctor profile
    @PutMapping("/{id}")
    public ResponseEntity<DoctorResponse> updateDoctor(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody DoctorRequest request) {

        accountAccessService.assertDoctorAccess(id, authentication);

        DoctorResponse response = doctorService.updateDoctor(id, request);

        return ResponseEntity.ok(response);
    }

    // Delete doctor profile
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDoctor(@PathVariable Long id) {

        doctorService.deleteDoctor(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<DoctorResponse> updateAvailability(@PathVariable Long id,
            @Valid @RequestBody DoctorStatusRequest request) {
        return ResponseEntity.ok(doctorService.updateAvailability(id, request.getAvailable()));
    }
}
