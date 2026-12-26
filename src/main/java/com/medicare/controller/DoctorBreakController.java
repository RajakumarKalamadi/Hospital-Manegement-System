
package com.medicare.controller;

import java.time.DayOfWeek;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.medicare.dto.DoctorBreakRequest;
import com.medicare.dto.DoctorBreakResponse;
import com.medicare.service.DoctorBreakService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/doctor-breaks")
public class DoctorBreakController {

    private final DoctorBreakService doctorBreakService;

    public DoctorBreakController(DoctorBreakService doctorBreakService) {
        this.doctorBreakService = doctorBreakService;
    }

    // CREATE BREAK
    @PostMapping
    public ResponseEntity<DoctorBreakResponse> createBreak(
            @Valid @RequestBody DoctorBreakRequest request) {

        DoctorBreakResponse response =
                doctorBreakService.createBreak(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // GET ALL BREAKS FOR A DOCTOR
    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<DoctorBreakResponse>> getBreaksByDoctor(
            @PathVariable Long doctorId) {

        return ResponseEntity.ok(
                doctorBreakService.getBreaksByDoctor(doctorId));
    }

    // GET BREAKS BY DAY
    @GetMapping("/doctor/{doctorId}/day/{dayOfWeek}")
    public ResponseEntity<List<DoctorBreakResponse>> getBreaksByDoctorAndDay(
            @PathVariable Long doctorId,
            @PathVariable DayOfWeek dayOfWeek) {

        return ResponseEntity.ok(
                doctorBreakService.getBreaksByDoctorAndDay(
                        doctorId, dayOfWeek));
    }

    // UPDATE BREAK
    @PutMapping("/{id}")
    public ResponseEntity<DoctorBreakResponse> updateBreak(
            @PathVariable Long id,
            @Valid @RequestBody DoctorBreakRequest request) {

        return ResponseEntity.ok(
                doctorBreakService.updateBreak(id, request));
    }

    // DELETE BREAK
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBreak(@PathVariable Long id) {

        doctorBreakService.deleteBreak(id);

        return ResponseEntity.noContent().build();
    }
}
