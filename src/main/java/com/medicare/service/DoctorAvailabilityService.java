
package com.medicare.service;

import com.medicare.dto.DoctorAvailabilityRequest;
import com.medicare.dto.DoctorAvailabilityResponse;
import com.medicare.entity.Doctor;
import com.medicare.entity.DoctorAvailability;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.DoctorAvailabilityRepository;
import com.medicare.repository.DoctorRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorAvailabilityService {

    private final DoctorAvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;

    public DoctorAvailabilityService(
            DoctorAvailabilityRepository availabilityRepository,
            DoctorRepository doctorRepository) {

        this.availabilityRepository = availabilityRepository;
        this.doctorRepository = doctorRepository;
    }

    // Create doctor availability
    @Transactional
    public DoctorAvailabilityResponse createAvailability(
            DoctorAvailabilityRequest request) {

        validateTimeRange(
                request.getStartTime(),
                request.getEndTime()
        );

        if (request.getAppointmentDurationMinutes() <= 0) {
            throw new IllegalArgumentException(
                    "Appointment duration must be greater than zero"
            );
        }

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with ID: " + request.getDoctorId()
                        )
                );

        List<DoctorAvailability> existingSchedules =
                availabilityRepository.findByDoctorIdAndDayOfWeek(
                        request.getDoctorId(),
                        request.getDayOfWeek()
                );

        boolean overlapping = existingSchedules.stream()
                .filter(DoctorAvailability::isActive)
                .anyMatch(existing ->
                        request.getStartTime().isBefore(existing.getEndTime())
                        && request.getEndTime().isAfter(existing.getStartTime())
                );

        if (overlapping) {
            throw new DuplicateResourceException(
                    "Doctor already has an overlapping schedule on this day"
            );
        }

        DoctorAvailability availability = new DoctorAvailability();

        availability.setDoctor(doctor);
        availability.setDayOfWeek(request.getDayOfWeek());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());
        availability.setAppointmentDurationMinutes(
                request.getAppointmentDurationMinutes()
        );

        DoctorAvailability saved =
                availabilityRepository.save(availability);

        return convertToResponse(saved);
    }

    // Get all availability records for a doctor
    @Transactional(readOnly = true)
    public List<DoctorAvailabilityResponse> getAvailabilityByDoctor(
            Long doctorId) {

        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException(
                    "Doctor not found with ID: " + doctorId
            );
        }

        return availabilityRepository.findByDoctorId(doctorId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get availability for a specific weekday
    @Transactional(readOnly = true)
    public List<DoctorAvailabilityResponse> getAvailabilityByDoctorAndDay(
            Long doctorId,
            java.time.DayOfWeek dayOfWeek) {

        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException(
                    "Doctor not found with ID: " + doctorId
            );
        }

        return availabilityRepository
                .findByDoctorIdAndDayOfWeek(doctorId, dayOfWeek)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Update availability
    @Transactional
    public DoctorAvailabilityResponse updateAvailability(
            Long id,
            DoctorAvailabilityRequest request) {

        DoctorAvailability availability =
                availabilityRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Availability not found with ID: " + id
                                )
                        );

        validateTimeRange(
                request.getStartTime(),
                request.getEndTime()
        );

        if (!availability.getDoctor().getId().equals(request.getDoctorId())) {
            throw new IllegalArgumentException(
                    "Availability cannot be reassigned to another doctor"
            );
        }

        if (request.getAppointmentDurationMinutes() <= 0) {
            throw new IllegalArgumentException(
                    "Appointment duration must be greater than zero"
            );
        }

        List<DoctorAvailability> existingSchedules =
                availabilityRepository.findByDoctorIdAndDayOfWeek(
                        request.getDoctorId(),
                        request.getDayOfWeek()
                );

        boolean overlapping = existingSchedules.stream()
                .filter(existing -> !existing.getId().equals(id))
                .filter(DoctorAvailability::isActive)
                .anyMatch(existing ->
                        request.getStartTime().isBefore(existing.getEndTime())
                        && request.getEndTime().isAfter(existing.getStartTime())
                );

        if (overlapping) {
            throw new DuplicateResourceException(
                    "Doctor already has an overlapping schedule on this day"
            );
        }

        availability.setDayOfWeek(request.getDayOfWeek());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());
        availability.setAppointmentDurationMinutes(
                request.getAppointmentDurationMinutes()
        );

        DoctorAvailability updated =
                availabilityRepository.save(availability);

        return convertToResponse(updated);
    }

    // Delete availability
    @Transactional
    public void deleteAvailability(Long id) {

        DoctorAvailability availability =
                availabilityRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Availability not found with ID: " + id
                                )
                        );

        availabilityRepository.delete(availability);
    }

    // Validate working hours
    private void validateTimeRange(
            java.time.LocalTime startTime,
            java.time.LocalTime endTime) {

        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException(
                    "Start time and end time are required"
            );
        }

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException(
                    "End time must be after start time"
            );
        }
    }

    // Convert entity to response DTO
    private DoctorAvailabilityResponse convertToResponse(
            DoctorAvailability availability) {

        Doctor doctor = availability.getDoctor();

        return new DoctorAvailabilityResponse(
                availability.getId(),
                doctor.getId(),
                doctor.getUser().getFullName(),
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.getAppointmentDurationMinutes(),
                availability.isActive()
        );
    }

    @Transactional
        public DoctorAvailabilityResponse updateAvailabilityStatus(
                Long id,
                boolean active) {

                DoctorAvailability availability =
                        availabilityRepository.findById(id)
                                .orElseThrow(() ->
                                        new ResourceNotFoundException(
                                                "Availability not found with ID: " + id
                                        )
                                );

                availability.setActive(active);

                DoctorAvailability updated =
                        availabilityRepository.save(availability);

                return convertToResponse(updated);
        }
}
