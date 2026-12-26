
package com.medicare.controller;

import com.medicare.dto.DoctorAvailabilityRequest;
import com.medicare.dto.AvailabilityStatusRequest;
import com.medicare.dto.DoctorAvailabilityResponse;
import com.medicare.service.DoctorAvailabilityService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.util.List;

@RestController
@RequestMapping("/api/doctor-availability")
public class DoctorAvailabilityController {

    private final DoctorAvailabilityService availabilityService;

    public DoctorAvailabilityController(
            DoctorAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    // Create doctor availability
    @PostMapping
    public ResponseEntity<DoctorAvailabilityResponse> createAvailability(
            @Valid @RequestBody DoctorAvailabilityRequest request) {

        DoctorAvailabilityResponse response =
                availabilityService.createAvailability(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all schedules for a doctor
    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<DoctorAvailabilityResponse>> getAvailabilityByDoctor(
            @PathVariable Long doctorId) {

        return ResponseEntity.ok(
                availabilityService.getAvailabilityByDoctor(doctorId)
        );
    }

    // Get schedules for a specific weekday
    @GetMapping("/doctor/{doctorId}/day/{dayOfWeek}")
    public ResponseEntity<List<DoctorAvailabilityResponse>> getAvailabilityByDoctorAndDay(
            @PathVariable Long doctorId,
            @PathVariable DayOfWeek dayOfWeek) {

        return ResponseEntity.ok(
                availabilityService.getAvailabilityByDoctorAndDay(
                        doctorId,
                        dayOfWeek
                )
        );
    }

    // Update availability
    @PutMapping("/{id}")
    public ResponseEntity<DoctorAvailabilityResponse> updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody DoctorAvailabilityRequest request) {

        return ResponseEntity.ok(
                availabilityService.updateAvailability(id, request)
        );
    }

    // Delete availability
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAvailability(@PathVariable Long id) {

        availabilityService.deleteAvailability(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DoctorAvailabilityResponse> updateAvailabilityStatus(
            @PathVariable Long id, @Valid @RequestBody AvailabilityStatusRequest request) {
        return ResponseEntity.ok(availabilityService.updateAvailabilityStatus(id, request.getActive()));
    }
}
