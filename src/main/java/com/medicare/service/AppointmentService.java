
package com.medicare.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medicare.dto.AppointmentRequest;
import com.medicare.dto.AppointmentResponse;
import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;
import com.medicare.entity.Doctor;
import com.medicare.entity.DoctorAvailability;
import com.medicare.entity.DoctorBreak;
import com.medicare.entity.Patient;

import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.AppointmentRepository;
import com.medicare.repository.DoctorAvailabilityRepository;
import com.medicare.repository.DoctorBreakRepository;
import com.medicare.repository.DoctorRepository;
import com.medicare.repository.PatientRepository;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository doctorAvailabilityRepository;
    private final DoctorBreakRepository doctorBreakRepository;
    private final NotificationService notificationService;
    private final BillingService billingService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            DoctorAvailabilityRepository doctorAvailabilityRepository,
            DoctorBreakRepository doctorBreakRepository,
            NotificationService notificationService,
            BillingService billingService) {

        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.doctorAvailabilityRepository = doctorAvailabilityRepository;
        this.doctorBreakRepository = doctorBreakRepository;
        this.notificationService = notificationService;
        this.billingService = billingService;
    }

    @Transactional
    public AppointmentResponse bookAppointment(AppointmentRequest request) {

        // 1. Find patient
        Patient patient = patientRepository.findByIdForUpdate(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        // 2. Find doctor
        Doctor doctor = doctorRepository.findByIdForUpdate(request.getDoctorId())
        .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        // 3. Check doctor availability
        if (!doctor.isAvailable()) {
            throw new IllegalArgumentException(
                    "Doctor is currently unavailable");
        }

        // 4. Check appointment date and time
        LocalDateTime appointmentDateTime = request.getAppointmentDateTime();

        if (appointmentDateTime == null ||
                !appointmentDateTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Appointment must be in the future");
        }

        // 5. Find doctor's availability for the requested weekday
        DayOfWeek dayOfWeek = appointmentDateTime.getDayOfWeek();

        List<DoctorAvailability> availabilities =
                doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        doctor.getId(), dayOfWeek);

        LocalTime requestedStart = appointmentDateTime.toLocalTime();

        DoctorAvailability matchingAvailability = null;

        for (DoctorAvailability availability : availabilities) {

            if (!availability.isActive()) {
                continue;
            }

            Integer duration = availability.getAppointmentDurationMinutes();

            if (duration == null || duration <= 0) {
                continue;
            }

            LocalTime requestedEnd = requestedStart.plusMinutes(duration);

            boolean fitsWorkingHours =
                    !requestedStart.isBefore(availability.getStartTime())
                    && !requestedEnd.isAfter(availability.getEndTime());

            boolean validInterval =
                    !requestedStart.isBefore(availability.getStartTime())
                    && java.time.Duration.between(
                            availability.getStartTime(),
                            requestedStart).getSeconds() % (duration * 60L) == 0
                    && appointmentDateTime.getSecond() == 0
                    && appointmentDateTime.getNano() == 0;

            if (fitsWorkingHours && validInterval) {
                matchingAvailability = availability;
                break;
            }
        }

        if (matchingAvailability == null) {
            throw new IllegalArgumentException(
                    "Requested appointment time is outside working hours or is not a valid appointment slot");
        }

        
        Integer appointmentDuration =
                matchingAvailability.getAppointmentDurationMinutes();

        LocalDateTime appointmentEndTime =
                appointmentDateTime.plusMinutes(appointmentDuration);
        
        List<DoctorBreak> doctorBreaks =
            doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                    doctor.getId(), dayOfWeek);

        for (DoctorBreak doctorBreak : doctorBreaks) {

            boolean overlapsBreak =
                    requestedStart.isBefore(doctorBreak.getEndTime())
                    && appointmentEndTime.toLocalTime()
                                        .isAfter(doctorBreak.getStartTime());

            if (overlapsBreak) {
                throw new IllegalArgumentException(
                        "Doctor is unavailable during the selected break time");
            }
        }
       
        List<AppointmentStatus> blockingStatuses = List.of(
                AppointmentStatus.PENDING,
                AppointmentStatus.CONFIRMED
        );

        
        boolean doctorHasConflict =
                appointmentRepository.existsDoctorAppointmentOverlap(
                        doctor.getId(),
                        appointmentDateTime,
                        appointmentEndTime,
                        blockingStatuses
                );

        if (doctorHasConflict) {
            throw new IllegalArgumentException(
                    "Doctor already has an appointment during this time");
        }

        boolean patientHasConflict =
        appointmentRepository.existsPatientAppointmentOverlap(
                patient.getId(),
                appointmentDateTime,
                appointmentEndTime,
                blockingStatuses
        );

        if (patientHasConflict) {
            throw new IllegalArgumentException(
                    "Patient already has an appointment during this time");
        }
        Appointment appointment = new Appointment();

        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDateTime(appointmentDateTime);
        appointment.setAppointmentDurationMinutes(appointmentDuration);
        appointment.setReason(request.getReason());
        appointment.setStatus(AppointmentStatus.PENDING);

        Appointment savedAppointment = appointmentRepository.save(appointment);
        notifyParticipants(savedAppointment, "Appointment requested",
                "Your appointment is pending confirmation for " + appointmentDateTime, "APPOINTMENT");

        return convertToResponse(savedAppointment);
    }


    @Transactional(readOnly = true)
    public List<AppointmentResponse> getPatientAppointments(Long patientId) {

        // Verify that the patient exists
        patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Patient not found with ID: " + patientId));

        // Retrieve appointments, newest first
        List<Appointment> appointments =
                appointmentRepository
                        .findByPatientIdOrderByAppointmentDateTimeDesc(patientId);

        // Convert entities into response DTOs
        return appointments.stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorAppointments(Long doctorId) {

        // Verify doctor exists
        doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Doctor not found with ID: " + doctorId));

        // Retrieve doctor's appointments
        List<Appointment> appointments =
                appointmentRepository.findByDoctorId(doctorId);

        // Convert entities to DTOs
        return appointments.stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointmentById(Long appointmentId) {

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Appointment not found with ID: " + appointmentId));

        return convertToResponse(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentsByStatus(
            AppointmentStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Appointment status is required");
        }

   List<Appointment> appointments =
        appointmentRepository
                .findByStatusOrderByAppointmentDateTimeAsc(status);

        return appointments.stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentsByDate(LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException("Appointment date is required");
        }

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        List<Appointment> appointments =
                appointmentRepository
                        .findByAppointmentDateTimeBetweenOrderByAppointmentDateTimeAsc(
                                start, end);

        return appointments.stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorAppointmentsByDate(
            Long doctorId, LocalDate date) {

        doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Doctor not found with ID: " + doctorId));

        if (date == null) {
            throw new IllegalArgumentException(
                    "Appointment date is required");
        }

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        List<Appointment> appointments =
                appointmentRepository
                        .findByDoctorIdAndAppointmentDateTimeBetween(
                                doctorId, start, end);

        return appointments.stream()
                .sorted((a, b) -> a.getAppointmentDateTime()
                        .compareTo(b.getAppointmentDateTime()))
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional
    public AppointmentResponse updateAppointmentStatus(
            Long appointmentId,
            AppointmentStatus newStatus) {

        // 1. Find appointment
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Appointment not found with ID: " + appointmentId));

        // 2. Validate requested status
        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Appointment status is required");
        }

        AppointmentStatus currentStatus = appointment.getStatus();

        // 3. Check allowed status transitions
        boolean validTransition = switch (currentStatus) {
            case PENDING ->
                    newStatus == AppointmentStatus.CONFIRMED
                    || newStatus == AppointmentStatus.REJECTED
                    || newStatus == AppointmentStatus.CANCELLED;

            case CONFIRMED ->
                    newStatus == AppointmentStatus.COMPLETED
                    || newStatus == AppointmentStatus.CANCELLED;

            case COMPLETED, CANCELLED, REJECTED -> false;
        };

        if (!validTransition) {
            throw new IllegalArgumentException(
                    "Cannot change appointment status from "
                    + currentStatus + " to " + newStatus);
        }

        // 4. Update and save
        appointment.setStatus(newStatus);

        Appointment updatedAppointment =
                appointmentRepository.save(appointment);
        if (newStatus == AppointmentStatus.COMPLETED) {
            billingService.createForCompletedAppointment(updatedAppointment.getId());
        }
        notifyParticipants(updatedAppointment, "Appointment " + newStatus.name().toLowerCase(),
                "Your appointment status changed to " + newStatus.name().toLowerCase(), "APPOINTMENT");

        return convertToResponse(updatedAppointment);
    }

    private AppointmentResponse convertToResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getPatient().getUser().getFullName(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getUser().getFullName(),
                appointment.getAppointmentDateTime(),
                appointment.getReason(),
                appointment.getStatus(),
                appointment.getCreatedAt()
        );
    }

    @Transactional
        public AppointmentResponse rescheduleAppointment(
                Long appointmentId,
                LocalDateTime newDateTime) {

                // 1. Find existing appointment
                Appointment appointment = appointmentRepository.findById(appointmentId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Appointment not found with ID: " + appointmentId));

                // 2. Validate appointment status
                if (appointment.getStatus() != AppointmentStatus.PENDING
                        && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
                        throw new IllegalArgumentException(
                                "Only pending or confirmed appointments can be rescheduled");
                }

                // 3. Validate new date and time
                if (newDateTime == null || !newDateTime.isAfter(LocalDateTime.now())) {
                        throw new IllegalArgumentException(
                                "New appointment date and time must be in the future");
                }

                if (newDateTime.getSecond() != 0 || newDateTime.getNano() != 0) {
                        throw new IllegalArgumentException(
                                "Appointment time must be in whole minutes");
                }

                // 4. Get existing patient and doctor
                Patient patient = appointment.getPatient();
                Doctor doctor = appointment.getDoctor();

                if (!doctor.isAvailable()) {
                        throw new IllegalArgumentException("Doctor is currently unavailable");
                }

                // 5. Find doctor's availability for the new weekday
                DayOfWeek dayOfWeek = newDateTime.getDayOfWeek();

                List<DoctorAvailability> availabilities =
                        doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                                doctor.getId(), dayOfWeek);

                LocalTime requestedStart = newDateTime.toLocalTime();

                DoctorAvailability matchingAvailability = null;

                for (DoctorAvailability availability : availabilities) {

                        if (!availability.isActive()) {
                        continue;
                        }

                        Integer duration = availability.getAppointmentDurationMinutes();

                        if (duration == null || duration <= 0) {
                        continue;
                        }

                        LocalTime requestedEnd = requestedStart.plusMinutes(duration);

                        boolean fitsWorkingHours =
                                !requestedStart.isBefore(availability.getStartTime())
                                && !requestedEnd.isAfter(availability.getEndTime());

                        boolean validInterval =
                                java.time.Duration.between(
                                        availability.getStartTime(),
                                        requestedStart).getSeconds() % (duration * 60L) == 0;

                        if (fitsWorkingHours && validInterval) {
                        matchingAvailability = availability;
                        break;
                        }
                }

                if (matchingAvailability == null) {
                        throw new IllegalArgumentException(
                                "Requested time is outside working hours or is not a valid slot");
                }

                // 6. Calculate new appointment end time
                Integer duration = matchingAvailability.getAppointmentDurationMinutes();

                LocalDateTime newEndTime = newDateTime.plusMinutes(duration);

                // 7. Check doctor breaks
                List<DoctorBreak> doctorBreaks =
                        doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                                doctor.getId(), dayOfWeek);

                for (DoctorBreak doctorBreak : doctorBreaks) {

                        boolean overlapsBreak =
                                requestedStart.isBefore(doctorBreak.getEndTime())
                                && newEndTime.toLocalTime().isAfter(
                                        doctorBreak.getStartTime());

                        if (overlapsBreak) {
                        throw new IllegalArgumentException(
                                "Doctor is unavailable during the selected break time");
                        }
                }

                // 8. Check conflicts, excluding the current appointment
                List<AppointmentStatus> blockingStatuses = List.of(
                        AppointmentStatus.PENDING,
                        AppointmentStatus.CONFIRMED);

                boolean doctorHasConflict =
                        appointmentRepository.existsDoctorAppointmentOverlapExcludingCurrent(
                                doctor.getId(),
                                appointmentId,
                                newDateTime,
                                newEndTime,
                                blockingStatuses);

                if (doctorHasConflict) {
                        throw new IllegalArgumentException(
                                "Doctor already has an appointment during this time");
                }

                boolean patientHasConflict =
                        appointmentRepository.existsPatientAppointmentOverlapExcludingCurrent(
                                patient.getId(),
                                appointmentId,
                                newDateTime,
                                newEndTime,
                                blockingStatuses);

                if (patientHasConflict) {
                        throw new IllegalArgumentException(
                                "Patient already has an appointment during this time");
                }

                // 9. Update existing appointment
                appointment.setAppointmentDateTime(newDateTime);
                appointment.setAppointmentDurationMinutes(duration);

                Appointment updatedAppointment =
                        appointmentRepository.save(appointment);

                notifyParticipants(updatedAppointment, "Appointment rescheduled",
                        "Your appointment is now scheduled for " + newDateTime, "APPOINTMENT");

                return convertToResponse(updatedAppointment);
        }

    private void notifyParticipants(Appointment appointment, String title, String message, String type) {
        notificationService.createForUser(appointment.getPatient().getUser().getId(), title, message, type);
        notificationService.createForUser(appointment.getDoctor().getUser().getId(), title, message, type);
    }
    
}
