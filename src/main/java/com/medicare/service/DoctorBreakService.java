
package com.medicare.service;

import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medicare.dto.DoctorBreakRequest;
import com.medicare.dto.DoctorBreakResponse;
import com.medicare.entity.Doctor;
import com.medicare.entity.DoctorAvailability;
import com.medicare.entity.DoctorBreak;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.DoctorAvailabilityRepository;
import com.medicare.repository.DoctorBreakRepository;
import com.medicare.repository.DoctorRepository;

@Service
public class DoctorBreakService {

    private final DoctorBreakRepository doctorBreakRepository;
    private final DoctorAvailabilityRepository doctorAvailabilityRepository;
    private final DoctorRepository doctorRepository;

    public DoctorBreakService(
            DoctorBreakRepository doctorBreakRepository,
            DoctorAvailabilityRepository doctorAvailabilityRepository,
            DoctorRepository doctorRepository) {

        this.doctorBreakRepository = doctorBreakRepository;
        this.doctorAvailabilityRepository = doctorAvailabilityRepository;
        this.doctorRepository = doctorRepository;
    }

    // CREATE BREAK
    @Transactional
    public DoctorBreakResponse createBreak(DoctorBreakRequest request) {

        validateBreakTime(request.getStartTime(), request.getEndTime());

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Doctor not found with ID: " + request.getDoctorId()));

        validateBreakWithinAvailability(
                request.getDoctorId(),
                request.getDayOfWeek(),
                request.getStartTime(),
                request.getEndTime());

        validateNoOverlappingBreak(
                request.getDoctorId(),
                request.getDayOfWeek(),
                request.getStartTime(),
                request.getEndTime(),
                null);

        DoctorBreak doctorBreak = new DoctorBreak();
        doctorBreak.setDoctor(doctor);
        doctorBreak.setDayOfWeek(request.getDayOfWeek());
        doctorBreak.setStartTime(request.getStartTime());
        doctorBreak.setEndTime(request.getEndTime());
        doctorBreak.setReason(request.getReason());

        DoctorBreak savedBreak = doctorBreakRepository.save(doctorBreak);

        return convertToResponse(savedBreak);
    }

    // GET ALL BREAKS FOR A DOCTOR
    @Transactional(readOnly = true)
    public List<DoctorBreakResponse> getBreaksByDoctor(Long doctorId) {

        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException(
                    "Doctor not found with ID: " + doctorId);
        }

        return doctorBreakRepository.findByDoctorId(doctorId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // GET BREAKS FOR A DOCTOR ON A PARTICULAR DAY
    @Transactional(readOnly = true)
    public List<DoctorBreakResponse> getBreaksByDoctorAndDay(
            Long doctorId,
            java.time.DayOfWeek dayOfWeek) {

        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException(
                    "Doctor not found with ID: " + doctorId);
        }

        return doctorBreakRepository
                .findByDoctorIdAndDayOfWeek(doctorId, dayOfWeek)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // UPDATE BREAK
    @Transactional
    public DoctorBreakResponse updateBreak(
            Long id,
            DoctorBreakRequest request) {

        DoctorBreak existingBreak = doctorBreakRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Break not found with ID: " + id));

        validateBreakTime(request.getStartTime(), request.getEndTime());

        if (!existingBreak.getDoctor().getId().equals(request.getDoctorId())) {
            throw new IllegalArgumentException(
                    "Doctor ID cannot be changed for an existing break");
        }

        validateBreakWithinAvailability(
                request.getDoctorId(),
                request.getDayOfWeek(),
                request.getStartTime(),
                request.getEndTime());

        validateNoOverlappingBreak(
                request.getDoctorId(),
                request.getDayOfWeek(),
                request.getStartTime(),
                request.getEndTime(),
                id);

        existingBreak.setDayOfWeek(request.getDayOfWeek());
        existingBreak.setStartTime(request.getStartTime());
        existingBreak.setEndTime(request.getEndTime());
        existingBreak.setReason(request.getReason());

        return convertToResponse(
                doctorBreakRepository.save(existingBreak));
    }

    // DELETE BREAK
    @Transactional
    public void deleteBreak(Long id) {

        DoctorBreak doctorBreak = doctorBreakRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Break not found with ID: " + id));

        doctorBreakRepository.delete(doctorBreak);
    }

    // VALIDATE START AND END TIME
    private void validateBreakTime(
            LocalTime startTime,
            LocalTime endTime) {

        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException(
                    "Break start time and end time are required");
        }

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException(
                    "Break end time must be after start time");
        }
    }

    // BREAK MUST FIT INSIDE ONE AVAILABILITY PERIOD
    private void validateBreakWithinAvailability(
            Long doctorId,
            java.time.DayOfWeek dayOfWeek,
            LocalTime breakStart,
            LocalTime breakEnd) {

        List<DoctorAvailability> availabilities =
                doctorAvailabilityRepository
                        .findByDoctorIdAndDayOfWeek(doctorId, dayOfWeek);

        boolean fitsInsideAvailability = availabilities.stream()
                .filter(DoctorAvailability::isActive)
                .anyMatch(availability ->
                        !breakStart.isBefore(availability.getStartTime())
                        && !breakEnd.isAfter(availability.getEndTime()));

        if (!fitsInsideAvailability) {
            throw new IllegalArgumentException(
                    "Break must be entirely within an active doctor availability period");
        }
    }

    // PREVENT OVERLAPPING BREAKS
    private void validateNoOverlappingBreak(
            Long doctorId,
            java.time.DayOfWeek dayOfWeek,
            LocalTime newStart,
            LocalTime newEnd,
            Long excludedBreakId) {

        List<DoctorBreak> existingBreaks =
                doctorBreakRepository
                        .findByDoctorIdAndDayOfWeek(doctorId, dayOfWeek);

        boolean overlaps = existingBreaks.stream()
                .filter(existing -> excludedBreakId == null
                        || !existing.getId().equals(excludedBreakId))
                .anyMatch(existing ->
                        newStart.isBefore(existing.getEndTime())
                        && newEnd.isAfter(existing.getStartTime()));

        if (overlaps) {
            throw new DuplicateResourceException(
                    "Doctor already has an overlapping break on this day");
        }
    }

    // CONVERT ENTITY TO RESPONSE DTO
    // CONVERT ENTITY TO RESPONSE DTO
    private DoctorBreakResponse convertToResponse(DoctorBreak doctorBreak) {

        return new DoctorBreakResponse(
                doctorBreak.getId(),
                doctorBreak.getDoctor().getId(),
                doctorBreak.getDoctor().getUser().getFullName(),
                doctorBreak.getDayOfWeek(),
                doctorBreak.getStartTime(),
                doctorBreak.getEndTime(),
                doctorBreak.getReason()
        );
    }
}
