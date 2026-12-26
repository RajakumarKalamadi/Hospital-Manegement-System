
package com.medicare.controller;

import com.medicare.dto.PatientRequest;
import com.medicare.dto.PatientResponse;
import com.medicare.service.PatientService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.medicare.dto.PatientUpdateRequest;
import java.util.List;
import org.springframework.security.core.Authentication;
import com.medicare.service.AccountAccessService;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;
    private final AccountAccessService accountAccessService;

    public PatientController(PatientService patientService, AccountAccessService accountAccessService) {
        this.patientService = patientService;
        this.accountAccessService = accountAccessService;
    }

    // Create patient profile
    @PostMapping
    public ResponseEntity<PatientResponse> createPatient(
            @Valid @RequestBody PatientRequest request) {

        PatientResponse response = patientService.createPatient(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all patients
    @GetMapping
    public ResponseEntity<List<PatientResponse>> getAllPatients() {

        return ResponseEntity.ok(patientService.getAllPatients());
    }

    // Get patient by ID
    @GetMapping("/{id}")
    public ResponseEntity<PatientResponse> getPatientById(
            Authentication authentication,
            @PathVariable Long id) {

        accountAccessService.assertPatientAccess(id, authentication);

        return ResponseEntity.ok(patientService.getPatientById(id));
    }

    // Get patient by user ID
    @GetMapping("/user/{userId}")
    public ResponseEntity<PatientResponse> getPatientByUserId(
            Authentication authentication,
            @PathVariable Long userId) {

        accountAccessService.assertPatientUserAccess(userId, authentication);

        return ResponseEntity.ok(
                patientService.getPatientByUserId(userId)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientResponse> updatePatient(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody PatientUpdateRequest request) {

        accountAccessService.assertPatientAccess(id, authentication);

        PatientResponse response = patientService.updatePatient(id, request);

        return ResponseEntity.ok(response);
    }

    // Delete patient profile
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePatient(@PathVariable Long id) {

        patientService.deletePatient(id);

        return ResponseEntity.noContent().build();
    }
}
