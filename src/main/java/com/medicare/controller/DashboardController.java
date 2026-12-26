package com.medicare.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.medicare.dto.AdminDashboardResponse;
import com.medicare.dto.PersonalDashboardResponse;
import com.medicare.service.AccountAccessService;
import com.medicare.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;
    private final AccountAccessService accountAccessService;
    public DashboardController(DashboardService dashboardService, AccountAccessService accountAccessService) {
        this.dashboardService = dashboardService;
        this.accountAccessService = accountAccessService;
    }

    @GetMapping("/admin")
    public ResponseEntity<AdminDashboardResponse> admin() {
        return ResponseEntity.ok(dashboardService.adminSummary());
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<PersonalDashboardResponse> patient(Authentication authentication,
            @PathVariable Long patientId) {
        accountAccessService.assertPatientAccess(patientId, authentication);
        return ResponseEntity.ok(dashboardService.patientSummary(patientId));
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<PersonalDashboardResponse> doctor(Authentication authentication,
            @PathVariable Long doctorId) {
        accountAccessService.assertDoctorAccess(doctorId, authentication);
        return ResponseEntity.ok(dashboardService.doctorSummary(doctorId));
    }
}
