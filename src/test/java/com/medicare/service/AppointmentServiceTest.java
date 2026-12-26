
package com.medicare.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import com.medicare.dto.AppointmentRequest;
import com.medicare.dto.AppointmentResponse;
import com.medicare.entity.*;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DoctorAvailabilityRepository doctorAvailabilityRepository;

    @Mock
    private DoctorBreakRepository doctorBreakRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private BillingService billingService;

    @InjectMocks
    private AppointmentService appointmentService;

    @Test
    void bookAppointment_shouldSaveAppointment_whenRequestIsValid() {

        Patient patient = mock(Patient.class);
        User patientUser = new User();
        patientUser.setFullName("Test Patient");

        when(patient.getId()).thenReturn(2L);
        when(patient.getUser()).thenReturn(patientUser);

        Doctor doctor = mock(Doctor.class);
        User doctorUser = new User();
        doctorUser.setFullName("Test Doctor");

        when(doctor.getId()).thenReturn(3L);
        when(doctor.getUser()).thenReturn(doctorUser);
        when(doctor.isAvailable()).thenReturn(true);

        when(patientRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(patient));

        when(doctorRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(doctor));

        LocalDate nextMonday = LocalDate.now()
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        LocalDateTime appointmentDateTime =
                LocalDateTime.of(nextMonday, LocalTime.of(9, 0));

        DoctorAvailability availability = new DoctorAvailability();
        availability.setDayOfWeek(DayOfWeek.MONDAY);
        availability.setStartTime(LocalTime.of(8, 0));
        availability.setEndTime(LocalTime.of(16, 0));
        availability.setAppointmentDurationMinutes(30);
        availability.setActive(true);

        when(doctorAvailabilityRepository
                .findByDoctorIdAndDayOfWeek(3L, DayOfWeek.MONDAY))
                .thenReturn(List.of(availability));

        when(doctorBreakRepository
                .findByDoctorIdAndDayOfWeek(3L, DayOfWeek.MONDAY))
                .thenReturn(List.of());

        when(appointmentRepository.existsDoctorAppointmentOverlap(
                eq(3L), eq(appointmentDateTime),
                any(LocalDateTime.class), anyList()))
                .thenReturn(false);

        when(appointmentRepository.existsPatientAppointmentOverlap(
                eq(2L), eq(appointmentDateTime),
                any(LocalDateTime.class), anyList()))
                .thenReturn(false);

        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentRequest request = new AppointmentRequest();
        request.setPatientId(2L);
        request.setDoctorId(3L);
        request.setAppointmentDateTime(appointmentDateTime);
        request.setReason("Regular checkup");

        AppointmentResponse response =
                appointmentService.bookAppointment(request);

        assertNotNull(response);
        assertEquals(2L, response.getPatientId());
        assertEquals(3L, response.getDoctorId());
        assertEquals("Test Patient", response.getPatientName());
        assertEquals("Test Doctor", response.getDoctorName());
        assertEquals(AppointmentStatus.PENDING, response.getStatus());
        assertEquals(appointmentDateTime, response.getAppointmentDateTime());

        verify(appointmentRepository, times(1))
                .save(any(Appointment.class));
    }

    @Test
        void bookAppointment_shouldReject_whenDoctorHasOverlappingAppointment() {

                Patient patient = mock(Patient.class);
                // when(patient.getId()).thenReturn(2L);

                Doctor doctor = mock(Doctor.class);
                when(doctor.getId()).thenReturn(3L);
                when(doctor.isAvailable()).thenReturn(true);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                LocalDate nextMonday = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                LocalDateTime appointmentDateTime =
                        LocalDateTime.of(nextMonday, LocalTime.of(9, 0));

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(DayOfWeek.MONDAY);
                availability.setStartTime(LocalTime.of(8, 0));
                availability.setEndTime(LocalTime.of(16, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of());

                when(appointmentRepository.existsDoctorAppointmentOverlap(
                        eq(3L),
                        eq(appointmentDateTime),
                        any(LocalDateTime.class),
                        anyList()))
                        .thenReturn(true);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(appointmentDateTime);
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Doctor already has an appointment during this time",
                        exception.getMessage()
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));
        }

    @Test
        void bookAppointment_shouldReject_whenPatientHasOverlappingAppointment() {

                Patient patient = mock(Patient.class);
                when(patient.getId()).thenReturn(2L);

                Doctor doctor = mock(Doctor.class);
                when(doctor.getId()).thenReturn(3L);
                when(doctor.isAvailable()).thenReturn(true);

                LocalDate nextMonday = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));
                LocalDateTime appointmentTime =
                        LocalDateTime.of(nextMonday, LocalTime.of(10, 0));

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(appointmentTime);
                request.setReason("Regular checkup");

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(DayOfWeek.MONDAY);
                availability.setStartTime(LocalTime.of(8, 0));
                availability.setEndTime(LocalTime.of(16, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of());

                when(appointmentRepository.existsDoctorAppointmentOverlap(
                        eq(3L),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class),
                        anyList()))
                        .thenReturn(false);

                when(appointmentRepository.existsPatientAppointmentOverlap(
                        eq(2L),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class),
                        anyList()))
                        .thenReturn(true);

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Patient already has an appointment during this time",
                        exception.getMessage()
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));
        }

        @Test
        void bookAppointment_shouldReject_whenDoctorIsUnavailable() {


                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(false);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Doctor is currently unavailable",
                        exception.getMessage()
                );

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository,
                        appointmentRepository
                );
        }

        @Test
        void bookAppointment_shouldReject_whenAppointmentDateIsInPast() {

        
                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(
                        LocalDateTime.now().minusDays(1)
                );
                request.setReason("Regular checkup");

                
                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Appointment must be in the future",
                        exception.getMessage()
                );

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository,
                        appointmentRepository
                );
        }

        @Test
        void bookAppointment_shouldReject_whenDoctorHasNoAvailability() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                LocalDateTime appointmentTime = LocalDateTime.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                        .withHour(9)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(appointmentTime);
                request.setReason("Regular checkup");

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of());

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Requested appointment time is outside working hours or is not a valid appointment slot",
                        exception.getMessage()
                );

                verifyNoInteractions(
                        doctorBreakRepository,
                        appointmentRepository
                );
        }


        @Test
        void bookAppointment_shouldReject_whenAvailabilityIsInactive() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);
                DoctorAvailability availability = mock(DoctorAvailability.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                when(availability.isActive()).thenReturn(false);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                LocalDateTime appointmentTime = LocalDateTime.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                        .withHour(9)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(appointmentTime);
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Requested appointment time is outside working hours or is not a valid appointment slot",
                        exception.getMessage()
                );

                verifyNoInteractions(
                        doctorBreakRepository,
                        appointmentRepository
                );
        }

        @Test
        void bookAppointment_shouldReject_whenAppointmentOverlapsDoctorBreak() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                DoctorAvailability availability = mock(DoctorAvailability.class);
                DoctorBreak doctorBreak = mock(DoctorBreak.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                when(availability.isActive()).thenReturn(true);
                when(availability.getStartTime()).thenReturn(LocalTime.of(8, 0));
                when(availability.getEndTime()).thenReturn(LocalTime.of(16, 0));
                when(availability.getAppointmentDurationMinutes()).thenReturn(30);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(doctorBreak));

                when(doctorBreak.getStartTime()).thenReturn(LocalTime.of(11, 30));
                when(doctorBreak.getEndTime()).thenReturn(LocalTime.of(12, 30));

                LocalDateTime appointmentTime = LocalDateTime.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                        .withHour(12)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(appointmentTime);
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Doctor is unavailable during the selected break time",
                        exception.getMessage()
                );

                verifyNoInteractions(appointmentRepository);
        }


        @Test
        void bookAppointment_shouldAccept_whenAppointmentEndsExactlyAtClosingTime() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                User patientUser = new User();
                patientUser.setFullName("Test Patient");

                User doctorUser = new User();
                doctorUser.setFullName("Test Doctor");

                when(patient.getId()).thenReturn(2L);
                when(patient.getUser()).thenReturn(patientUser);

                when(doctor.getId()).thenReturn(3L);
                when(doctor.getUser()).thenReturn(doctorUser);
                when(doctor.isAvailable()).thenReturn(true);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                LocalDate nextMonday = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                LocalDateTime appointmentDateTime =
                        LocalDateTime.of(nextMonday, LocalTime.of(15, 30));

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(DayOfWeek.MONDAY);
                availability.setStartTime(LocalTime.of(8, 0));
                availability.setEndTime(LocalTime.of(16, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of());

                when(appointmentRepository.existsDoctorAppointmentOverlap(
                        eq(3L), eq(appointmentDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(false);

                when(appointmentRepository.existsPatientAppointmentOverlap(
                        eq(2L), eq(appointmentDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(false);

                when(appointmentRepository.save(any(Appointment.class)))
                        .thenAnswer(invocation -> invocation.getArgument(0));

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(appointmentDateTime);
                request.setReason("Regular checkup");

                AppointmentResponse response =
                        appointmentService.bookAppointment(request);

                assertNotNull(response);
                assertEquals(appointmentDateTime, response.getAppointmentDateTime());
                assertEquals(AppointmentStatus.PENDING, response.getStatus());

                verify(appointmentRepository, times(1))
                        .save(any(Appointment.class));
        }

       @Test
        void bookAppointment_shouldReject_whenAppointmentTimeIsNotValidSlot() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                // when(patient.getId()).thenReturn(2L);
                when(doctor.getId()).thenReturn(3L);
                when(doctor.isAvailable()).thenReturn(true);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                LocalDate nextMonday = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                LocalDateTime appointmentDateTime =
                        LocalDateTime.of(nextMonday, LocalTime.of(9, 15));

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(DayOfWeek.MONDAY);
                availability.setStartTime(LocalTime.of(8, 0));
                availability.setEndTime(LocalTime.of(16, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(appointmentDateTime);
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Requested appointment time is outside working hours or is not a valid appointment slot",
                        exception.getMessage()
                );

                verify(appointmentRepository, never()).save(any(Appointment.class));
        }

        @Test
        void bookAppointment_shouldReject_whenPatientDoesNotExist() {

                when(patientRepository.findByIdForUpdate(99L))
                        .thenReturn(Optional.empty());

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(99L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(
                        LocalDateTime.now().plusDays(7)
                );
                request.setReason("Regular checkup");

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                verify(doctorRepository, never()).findByIdForUpdate(anyLong());
                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository,
                        appointmentRepository
                );
        }

        @Test
        void bookAppointment_shouldReject_whenDoctorDoesNotExist() {

                Patient patient = mock(Patient.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(99L))
                        .thenReturn(Optional.empty());

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(99L);
                request.setAppointmentDateTime(
                        LocalDateTime.now().plusDays(7)
                );
                request.setReason("Regular checkup");

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository,
                        appointmentRepository
                );
        }

        @Test
        void bookAppointment_shouldReject_whenAppointmentDateIsCurrentTime() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(LocalDateTime.now());
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Appointment must be in the future",
                        exception.getMessage()
                );

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository,
                        appointmentRepository
                );
        }

        @Test
        void bookAppointment_shouldReject_whenAppointmentDateIsNull() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(null);
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Appointment must be in the future",
                        exception.getMessage()
                );

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository,
                        appointmentRepository
                );
        }

        @Test
        void bookAppointment_shouldReject_whenAppointmentEndsAfterClosingTime() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);
                DoctorAvailability availability = mock(DoctorAvailability.class);

                LocalDate appointmentDate = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(availability.isActive()).thenReturn(true);
                when(availability.getStartTime()).thenReturn(LocalTime.of(8, 0));
                when(availability.getEndTime()).thenReturn(LocalTime.of(16, 15));
                when(availability.getAppointmentDurationMinutes()).thenReturn(30);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(
                        LocalDateTime.of(appointmentDate, LocalTime.of(16, 0))
                );
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Requested appointment time is outside working hours or is not a valid appointment slot",
                        exception.getMessage()
                );

                verifyNoInteractions(doctorBreakRepository, appointmentRepository);
        }

        @Test
        void bookAppointment_shouldReject_whenAppointmentPartiallyOverlapsDoctorBreak() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);
                DoctorAvailability availability = mock(DoctorAvailability.class);
                DoctorBreak doctorBreak = mock(DoctorBreak.class);

                LocalDate appointmentDate = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(availability.isActive()).thenReturn(true);
                when(availability.getStartTime()).thenReturn(LocalTime.of(8, 0));
                when(availability.getEndTime()).thenReturn(LocalTime.of(16, 0));
                when(availability.getAppointmentDurationMinutes()).thenReturn(30);

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(doctorBreak));

                when(doctorBreak.getStartTime()).thenReturn(LocalTime.of(10, 15));
                when(doctorBreak.getEndTime()).thenReturn(LocalTime.of(10, 45));

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(
                        LocalDateTime.of(appointmentDate, LocalTime.of(10, 0))
                );
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Doctor is unavailable during the selected break time",
                        exception.getMessage()
                );

                verify(appointmentRepository, never()).save(any(Appointment.class));
        }

        @Test
        void bookAppointment_shouldReject_whenAppointmentDurationIsZero() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);
                DoctorAvailability availability = mock(DoctorAvailability.class);

                LocalDate appointmentDate = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                when(patientRepository.findByIdForUpdate(2L))
                        .thenReturn(Optional.of(patient));

                when(doctorRepository.findByIdForUpdate(3L))
                        .thenReturn(Optional.of(doctor));

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(availability.isActive()).thenReturn(true);
                when(availability.getAppointmentDurationMinutes()).thenReturn(0);

                AppointmentRequest request = new AppointmentRequest();
                request.setPatientId(2L);
                request.setDoctorId(3L);
                request.setAppointmentDateTime(
                        LocalDateTime.of(appointmentDate, LocalTime.of(10, 0))
                );
                request.setReason("Regular checkup");

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.bookAppointment(request)
                );

                assertEquals(
                        "Requested appointment time is outside working hours or is not a valid appointment slot",
                        exception.getMessage()
                );

                verifyNoInteractions(doctorBreakRepository, appointmentRepository);
        }

        @Test
        void updateAppointmentStatus_shouldReject_whenAppointmentDoesNotExist() {

                when(appointmentRepository.findById(99L))
                        .thenReturn(Optional.empty());

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.updateAppointmentStatus(
                                99L,
                                AppointmentStatus.CONFIRMED
                        )
                );

                verify(appointmentRepository, never()).save(any(Appointment.class));
        }

        @Test
        void updateAppointmentStatus_shouldReject_whenNewStatusIsNull() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.updateAppointmentStatus(1L, null)
                );

                assertEquals("Appointment status is required", exception.getMessage());

                verify(appointmentRepository, never()).save(any(Appointment.class));
        }


        @Test
        void updateAppointmentStatus_shouldConfirm_whenCurrentStatusIsPending() {

                Appointment appointment = mock(Appointment.class);
                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);
                User patientUser = mock(User.class);
                User doctorUser = mock(User.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(
                                AppointmentStatus.PENDING,
                                AppointmentStatus.CONFIRMED
                        );

                when(appointment.getPatient()).thenReturn(patient);
                when(patient.getId()).thenReturn(2L);
                when(patient.getUser()).thenReturn(patientUser);
                when(patientUser.getFullName()).thenReturn("Test Patient");

                when(appointment.getDoctor()).thenReturn(doctor);
                when(doctor.getId()).thenReturn(3L);
                when(doctor.getUser()).thenReturn(doctorUser);
                when(doctorUser.getFullName()).thenReturn("Test Doctor");

                when(appointment.getId()).thenReturn(1L);
                when(appointment.getAppointmentDateTime())
                        .thenReturn(LocalDateTime.now().plusDays(2));
                when(appointment.getReason()).thenReturn("Checkup");
                when(appointment.getCreatedAt()).thenReturn(LocalDateTime.now());

                when(appointmentRepository.save(appointment))
                        .thenReturn(appointment);

                AppointmentResponse response =
                        appointmentService.updateAppointmentStatus(
                                1L,
                                AppointmentStatus.CONFIRMED
                        );

                assertNotNull(response);
                assertEquals(AppointmentStatus.CONFIRMED, response.getStatus());

                verify(appointment).setStatus(AppointmentStatus.CONFIRMED);
                verify(appointmentRepository).save(appointment);
        }

        @Test
        void updateAppointmentStatus_shouldReject_whenPendingAppointmentIsCompleted() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.updateAppointmentStatus(
                                1L,
                                AppointmentStatus.COMPLETED
                        )
                );

                assertEquals(
                        "Cannot change appointment status from PENDING to COMPLETED",
                        exception.getMessage()
                );

                verify(appointmentRepository, never()).save(any(Appointment.class));
        }

        @Test
        void updateAppointmentStatus_shouldReject_whenConfirmedAppointmentIsRejected() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.CONFIRMED);

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.updateAppointmentStatus(
                                1L,
                                AppointmentStatus.REJECTED
                        )
                );

                assertEquals(
                        "Cannot change appointment status from CONFIRMED to REJECTED",
                        exception.getMessage()
                );

                verify(appointmentRepository, never()).save(any(Appointment.class));
        }

        @Test
        void updateAppointmentStatus_shouldComplete_whenConfirmedAppointmentIsCompleted() {

                Appointment appointment = mock(Appointment.class);
                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);
                User patientUser = mock(User.class);
                User doctorUser = mock(User.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(
                                AppointmentStatus.CONFIRMED,
                                AppointmentStatus.COMPLETED
                        );

                when(appointment.getPatient()).thenReturn(patient);
                when(patient.getId()).thenReturn(2L);
                when(patient.getUser()).thenReturn(patientUser);
                when(patientUser.getFullName()).thenReturn("Test Patient");

                when(appointment.getDoctor()).thenReturn(doctor);
                when(doctor.getId()).thenReturn(3L);
                when(doctor.getUser()).thenReturn(doctorUser);
                when(doctorUser.getFullName()).thenReturn("Test Doctor");

                when(appointment.getId()).thenReturn(1L);
                when(appointment.getAppointmentDateTime())
                        .thenReturn(LocalDateTime.now().plusDays(2));
                when(appointment.getReason()).thenReturn("Checkup");
                when(appointment.getCreatedAt()).thenReturn(LocalDateTime.now());

                when(appointmentRepository.save(appointment))
                        .thenReturn(appointment);

                AppointmentResponse response =
                        appointmentService.updateAppointmentStatus(
                                1L,
                                AppointmentStatus.COMPLETED
                        );

                assertNotNull(response);
                assertEquals(AppointmentStatus.COMPLETED, response.getStatus());

                verify(appointment).setStatus(AppointmentStatus.COMPLETED);
                verify(appointmentRepository).save(appointment);
        }


        @Test
        void updateAppointmentStatus_shouldReject_whenCompletedAppointmentIsCancelled() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.COMPLETED);

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.updateAppointmentStatus(
                                1L,
                                AppointmentStatus.CANCELLED
                        )
                );

                assertEquals(
                        "Cannot change appointment status from COMPLETED to CANCELLED",
                        exception.getMessage()
                );

                verify(appointmentRepository, never()).save(any(Appointment.class));
        }

        @Test
        void getPatientAppointments_shouldReject_whenPatientDoesNotExist() {

                when(patientRepository.findById(99L))
                        .thenReturn(Optional.empty());

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.getPatientAppointments(99L)
                );

                verify(appointmentRepository, never())
                        .findByPatientIdOrderByAppointmentDateTimeDesc(99L);
        }

        @Test
        void getPatientAppointments_shouldReturnEmptyList_whenPatientHasNoAppointments() {

                Patient patient = mock(Patient.class);

                when(patientRepository.findById(2L))
                        .thenReturn(Optional.of(patient));

                when(appointmentRepository
                        .findByPatientIdOrderByAppointmentDateTimeDesc(2L))
                        .thenReturn(List.of());

                List<AppointmentResponse> response =
                        appointmentService.getPatientAppointments(2L);

                assertNotNull(response);
                assertTrue(response.isEmpty());

                verify(appointmentRepository)
                        .findByPatientIdOrderByAppointmentDateTimeDesc(2L);
        }

        @Test
        void getDoctorAppointments_shouldReject_whenDoctorDoesNotExist() {

                when(doctorRepository.findById(99L))
                        .thenReturn(Optional.empty());

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.getDoctorAppointments(99L)
                );

                verify(appointmentRepository, never())
                        .findByDoctorId(99L);
        }

        @Test
        void getDoctorAppointments_shouldReturnEmptyList_whenDoctorHasNoAppointments() {

                Doctor doctor = mock(Doctor.class);

                when(doctorRepository.findById(3L))
                        .thenReturn(Optional.of(doctor));

                when(appointmentRepository.findByDoctorId(3L))
                        .thenReturn(List.of());

                List<AppointmentResponse> response =
                        appointmentService.getDoctorAppointments(3L);

                assertNotNull(response);
                assertTrue(response.isEmpty());

                verify(appointmentRepository).findByDoctorId(3L);
        }

        @Test
        void getAppointmentById_shouldReject_whenAppointmentDoesNotExist() {

                when(appointmentRepository.findById(99L))
                        .thenReturn(Optional.empty());

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.getAppointmentById(99L)
                );

                verify(appointmentRepository).findById(99L);
        }

        @Test
        void getAppointmentsByStatus_shouldReject_whenStatusIsNull() {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.getAppointmentsByStatus(null)
                );

                verify(appointmentRepository, never())
                        .findByStatusOrderByAppointmentDateTimeAsc(any(AppointmentStatus.class));
        }

        @Test
        void getAppointmentsByStatus_shouldReturnEmptyList_whenNoAppointmentsExist() {

                when(appointmentRepository
                        .findByStatusOrderByAppointmentDateTimeAsc(AppointmentStatus.PENDING))
                        .thenReturn(List.of());

                List<AppointmentResponse> result =
                        appointmentService.getAppointmentsByStatus(AppointmentStatus.PENDING);

                assertNotNull(result);
                assertTrue(result.isEmpty());

                verify(appointmentRepository)
                        .findByStatusOrderByAppointmentDateTimeAsc(AppointmentStatus.PENDING);
        }

        @Test
        void getAppointmentsByDate_shouldReject_whenDateIsNull() {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.getAppointmentsByDate(null)
                );

                verify(appointmentRepository, never())
                        .findByAppointmentDateTimeBetweenOrderByAppointmentDateTimeAsc(
                                any(LocalDateTime.class),
                                any(LocalDateTime.class)
                        );
        }

        @Test
        void getAppointmentsByDate_shouldReturnEmptyList_whenNoAppointmentsExist() {

                LocalDate date = LocalDate.of(2026, 12, 10);

                LocalDateTime start = date.atStartOfDay();
                LocalDateTime end = date.plusDays(1).atStartOfDay();

                when(appointmentRepository
                        .findByAppointmentDateTimeBetweenOrderByAppointmentDateTimeAsc(start, end))
                        .thenReturn(List.of());

                List<AppointmentResponse> result =
                        appointmentService.getAppointmentsByDate(date);

                assertNotNull(result);
                assertTrue(result.isEmpty());

                verify(appointmentRepository)
                        .findByAppointmentDateTimeBetweenOrderByAppointmentDateTimeAsc(start, end);
        }

        @Test
        void getDoctorAppointmentsByDate_shouldReject_whenDoctorDoesNotExist() {

                Long doctorId = 99L;
                LocalDate date = LocalDate.of(2026, 12, 10);

                when(doctorRepository.findById(doctorId))
                        .thenReturn(Optional.empty());

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.getDoctorAppointmentsByDate(doctorId, date)
                );

                verify(appointmentRepository, never())
                        .findByDoctorIdAndAppointmentDateTimeBetween(
                                eq(doctorId),
                                any(LocalDateTime.class),
                                any(LocalDateTime.class)
                );
        }

        @Test
        void getDoctorAppointmentsByDate_shouldReject_whenDateIsNull() {

                Long doctorId = 3L;

                Doctor doctor = mock(Doctor.class);

                when(doctorRepository.findById(doctorId))
                        .thenReturn(Optional.of(doctor));

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.getDoctorAppointmentsByDate(doctorId, null)
                );

                verify(appointmentRepository, never())
                        .findByDoctorIdAndAppointmentDateTimeBetween(
                                eq(doctorId),
                                any(LocalDateTime.class),
                                any(LocalDateTime.class)
                );
        }

        @Test
        void getDoctorAppointmentsByDate_shouldReturnEmptyList_whenNoAppointmentsExist() {

                Long doctorId = 3L;
                LocalDate date = LocalDate.of(2026, 12, 10);

                Doctor doctor = mock(Doctor.class);

                when(doctorRepository.findById(doctorId))
                        .thenReturn(Optional.of(doctor));

                LocalDateTime start = date.atStartOfDay();
                LocalDateTime end = date.plusDays(1).atStartOfDay();

                when(appointmentRepository.findByDoctorIdAndAppointmentDateTimeBetween(
                        doctorId, start, end))
                        .thenReturn(List.of());

                List<AppointmentResponse> result =
                        appointmentService.getDoctorAppointmentsByDate(doctorId, date);

                assertNotNull(result);
                assertTrue(result.isEmpty());

                verify(appointmentRepository)
                        .findByDoctorIdAndAppointmentDateTimeBetween(doctorId, start, end);
        }

        @Test
        void rescheduleAppointment_shouldUpdateAppointment_whenNewSlotIsValid() {

                // Arrange

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);

                User patientUser = new User();
                patientUser.setFullName("Test Patient");

                User doctorUser = new User();
                doctorUser.setFullName("Test Doctor");

                when(patient.getId()).thenReturn(2L);
                when(patient.getUser()).thenReturn(patientUser);

                when(doctor.getId()).thenReturn(3L);
                when(doctor.getUser()).thenReturn(doctorUser);
                when(doctor.isAvailable()).thenReturn(true);

                Appointment appointment = mock(Appointment.class);

                LocalDate nextMonday = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                LocalDateTime oldDateTime =
                        LocalDateTime.of(nextMonday, LocalTime.of(8, 0));

                LocalDateTime newDateTime =
                        LocalDateTime.of(nextMonday, LocalTime.of(9, 0));

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getId()).thenReturn(1L);
                when(appointment.getStatus()).thenReturn(AppointmentStatus.PENDING);
                when(appointment.getPatient()).thenReturn(patient);
                when(appointment.getDoctor()).thenReturn(doctor);

               when(appointment.getAppointmentDateTime())
                        .thenReturn(newDateTime);

                when(appointment.getReason()).thenReturn("Regular checkup");
                when(appointment.getCreatedAt()).thenReturn(LocalDateTime.now());

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(DayOfWeek.MONDAY);
                availability.setStartTime(LocalTime.of(8, 0));
                availability.setEndTime(LocalTime.of(16, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of());

                when(appointmentRepository.existsDoctorAppointmentOverlapExcludingCurrent(
                        eq(3L), eq(1L), eq(newDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(false);

                when(appointmentRepository.existsPatientAppointmentOverlapExcludingCurrent(
                        eq(2L), eq(1L), eq(newDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(false);

                when(appointmentRepository.save(appointment))
                        .thenReturn(appointment);

                // Act

                AppointmentResponse response =
                        appointmentService.rescheduleAppointment(1L, newDateTime);

                // Assert

                assertNotNull(response);

                assertEquals(1L, response.getId());
                assertEquals(newDateTime, response.getAppointmentDateTime());
                assertEquals(AppointmentStatus.PENDING, response.getStatus());

                verify(appointment).setAppointmentDateTime(newDateTime);
                verify(appointment).setAppointmentDurationMinutes(30);

                verify(appointmentRepository).save(appointment);
        }

        @Test
        void rescheduleAppointment_shouldReject_whenAppointmentDoesNotExist() {

                when(appointmentRepository.findById(99L))
                        .thenReturn(Optional.empty());

                LocalDateTime newDateTime = LocalDateTime.now().plusDays(7);

                assertThrows(
                        ResourceNotFoundException.class,
                        () -> appointmentService.rescheduleAppointment(
                                99L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldReject_whenAppointmentIsCompleted() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.COMPLETED);

                LocalDateTime newDateTime = LocalDateTime.now().plusDays(7);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldReject_whenAppointmentIsCancelled() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.CANCELLED);

                LocalDateTime newDateTime = LocalDateTime.now().plusDays(7);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }


        @Test
        void rescheduleAppointment_shouldReject_whenAppointmentIsRejected() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.REJECTED);

                LocalDateTime newDateTime = LocalDateTime.now().plusDays(7);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldReject_whenNewDateTimeIsInPast() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                LocalDateTime pastDateTime = LocalDateTime.now().minusDays(1);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, pastDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldReject_whenNewDateTimeContainsSeconds() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                LocalDateTime invalidDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(30)
                        .withNano(0);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, invalidDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldReject_whenNewDateTimeContainsNanoseconds() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                LocalDateTime invalidDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(0)
                        .withNano(500);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, invalidDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldReject_whenDoctorIsUnavailable() {

                Appointment appointment = mock(Appointment.class);
                Doctor doctor = mock(Doctor.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                when(appointment.getDoctor())
                        .thenReturn(doctor);

                when(doctor.isAvailable())
                        .thenReturn(false);

               LocalDateTime newDateTime = LocalDateTime.now()
                .plusDays(7)
                .withSecond(0)
                .withNano(0);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldReject_whenDoctorHasNoAvailabilityForSelectedDay() {

                Appointment appointment = mock(Appointment.class);
                Doctor doctor = mock(Doctor.class);
                Patient patient = mock(Patient.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                when(appointment.getDoctor())
                        .thenReturn(doctor);

                when(appointment.getPatient())
                        .thenReturn(patient);

                when(doctor.isAvailable())
                        .thenReturn(true);

                when(doctor.getId()).thenReturn(3L);

                LocalDateTime newDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(0)
                        .withNano(0);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of());

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(doctorBreakRepository);
        }

        @Test
        void rescheduleAppointment_shouldReject_whenRequestedTimeIsOutsideWorkingHours() {

                Appointment appointment = mock(Appointment.class);
                Doctor doctor = mock(Doctor.class);
                Patient patient = mock(Patient.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                when(appointment.getDoctor()).thenReturn(doctor);
                when(appointment.getPatient()).thenReturn(patient);

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                LocalDateTime newDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(0)
                        .withNano(0)
                        .withHour(18)
                        .withMinute(0);

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(newDateTime.getDayOfWeek());
                availability.setStartTime(LocalTime.of(9, 0));
                availability.setEndTime(LocalTime.of(17, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of(availability));

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(doctorBreakRepository);
        }


        @Test
        void rescheduleAppointment_shouldReject_whenRequestedTimeIsNotValidSlot() {

                Appointment appointment = mock(Appointment.class);
                Doctor doctor = mock(Doctor.class);
                Patient patient = mock(Patient.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                when(appointment.getDoctor()).thenReturn(doctor);
                when(appointment.getPatient()).thenReturn(patient);

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                LocalDateTime newDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(0)
                        .withNano(0)
                        .withHour(9)
                        .withMinute(15);

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(newDateTime.getDayOfWeek());
                availability.setStartTime(LocalTime.of(9, 0));
                availability.setEndTime(LocalTime.of(17, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of(availability));

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(doctorBreakRepository);
        }

        @Test
        void rescheduleAppointment_shouldReject_whenRequestedTimeOverlapsDoctorBreak() {

                Appointment appointment = mock(Appointment.class);
                Doctor doctor = mock(Doctor.class);
                Patient patient = mock(Patient.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                when(appointment.getDoctor()).thenReturn(doctor);
                when(appointment.getPatient()).thenReturn(patient);

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);

                LocalDateTime newDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(0)
                        .withNano(0)
                        .withHour(12)
                        .withMinute(0);

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(newDateTime.getDayOfWeek());
                availability.setStartTime(LocalTime.of(9, 0));
                availability.setEndTime(LocalTime.of(17, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of(availability));

                DoctorBreak doctorBreak = new DoctorBreak();
                doctorBreak.setStartTime(LocalTime.of(12, 0));
                doctorBreak.setEndTime(LocalTime.of(13, 0));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of(doctorBreak));

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));
        }

        @Test
        void rescheduleAppointment_shouldReject_whenDoctorHasAnotherAppointment() {

                Appointment appointment = mock(Appointment.class);
                Doctor doctor = mock(Doctor.class);
                Patient patient = mock(Patient.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                when(appointment.getDoctor()).thenReturn(doctor);
                when(appointment.getPatient()).thenReturn(patient);

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);
                // when(patient.getId()).thenReturn(2L);

                LocalDateTime newDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(0)
                        .withNano(0)
                        .withHour(10)
                        .withMinute(0);

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(newDateTime.getDayOfWeek());
                availability.setStartTime(LocalTime.of(9, 0));
                availability.setEndTime(LocalTime.of(17, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of());

                when(appointmentRepository.existsDoctorAppointmentOverlapExcludingCurrent(
                        eq(3L), eq(1L), eq(newDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(true);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verify(appointmentRepository, never())
                        .existsPatientAppointmentOverlapExcludingCurrent(
                                anyLong(), anyLong(),
                                any(LocalDateTime.class),
                                any(LocalDateTime.class),
                                anyList());
        }

        @Test
        void rescheduleAppointment_shouldReject_whenPatientHasAnotherAppointment() {

                Appointment appointment = mock(Appointment.class);
                Doctor doctor = mock(Doctor.class);
                Patient patient = mock(Patient.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                when(appointment.getDoctor()).thenReturn(doctor);
                when(appointment.getPatient()).thenReturn(patient);

                when(doctor.isAvailable()).thenReturn(true);
                when(doctor.getId()).thenReturn(3L);
                when(patient.getId()).thenReturn(2L);

                LocalDateTime newDateTime = LocalDateTime.now()
                        .plusDays(7)
                        .withSecond(0)
                        .withNano(0)
                        .withHour(10)
                        .withMinute(0);

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(newDateTime.getDayOfWeek());
                availability.setStartTime(LocalTime.of(9, 0));
                availability.setEndTime(LocalTime.of(17, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, newDateTime.getDayOfWeek()))
                        .thenReturn(List.of());

                when(appointmentRepository.existsDoctorAppointmentOverlapExcludingCurrent(
                        eq(3L), eq(1L), eq(newDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(false);

                when(appointmentRepository.existsPatientAppointmentOverlapExcludingCurrent(
                        eq(2L), eq(1L), eq(newDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(true);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(
                                1L, newDateTime)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));
        }

        @Test
        void rescheduleAppointment_shouldReject_whenNewDateTimeIsNull() {

                Appointment appointment = mock(Appointment.class);

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.PENDING);

                assertThrows(
                        IllegalArgumentException.class,
                        () -> appointmentService.rescheduleAppointment(1L, null)
                );

                verify(appointmentRepository, never())
                        .save(any(Appointment.class));

                verifyNoInteractions(
                        doctorAvailabilityRepository,
                        doctorBreakRepository
                );
        }

        @Test
        void rescheduleAppointment_shouldUpdateAppointment_whenConfirmedAppointmentIsValid() {

                Patient patient = mock(Patient.class);
                Doctor doctor = mock(Doctor.class);
                Appointment appointment = mock(Appointment.class);

                User patientUser = new User();
                patientUser.setFullName("Test Patient");

                User doctorUser = new User();
                doctorUser.setFullName("Test Doctor");

                when(patient.getId()).thenReturn(2L);
                when(patient.getUser()).thenReturn(patientUser);

                when(doctor.getId()).thenReturn(3L);
                when(doctor.getUser()).thenReturn(doctorUser);
                when(doctor.isAvailable()).thenReturn(true);

                LocalDate nextMonday = LocalDate.now()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

                LocalDateTime newDateTime =
                        LocalDateTime.of(nextMonday, LocalTime.of(10, 0));

                when(appointmentRepository.findById(1L))
                        .thenReturn(Optional.of(appointment));

                when(appointment.getId()).thenReturn(1L);
                when(appointment.getStatus())
                        .thenReturn(AppointmentStatus.CONFIRMED);
                when(appointment.getPatient()).thenReturn(patient);
                when(appointment.getDoctor()).thenReturn(doctor);
                when(appointment.getAppointmentDateTime())
                        .thenReturn(newDateTime);
                when(appointment.getReason()).thenReturn("Regular checkup");
                when(appointment.getCreatedAt()).thenReturn(LocalDateTime.now());

                DoctorAvailability availability = new DoctorAvailability();
                availability.setDayOfWeek(DayOfWeek.MONDAY);
                availability.setStartTime(LocalTime.of(9, 0));
                availability.setEndTime(LocalTime.of(17, 0));
                availability.setAppointmentDurationMinutes(30);
                availability.setActive(true);

                when(doctorAvailabilityRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of(availability));

                when(doctorBreakRepository.findByDoctorIdAndDayOfWeek(
                        3L, DayOfWeek.MONDAY))
                        .thenReturn(List.of());

                when(appointmentRepository.existsDoctorAppointmentOverlapExcludingCurrent(
                        eq(3L), eq(1L), eq(newDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(false);

                when(appointmentRepository.existsPatientAppointmentOverlapExcludingCurrent(
                        eq(2L), eq(1L), eq(newDateTime),
                        any(LocalDateTime.class), anyList()))
                        .thenReturn(false);

                when(appointmentRepository.save(appointment))
                        .thenReturn(appointment);

                AppointmentResponse response =
                        appointmentService.rescheduleAppointment(1L, newDateTime);

                assertNotNull(response);
                assertEquals(1L, response.getId());
                assertEquals(AppointmentStatus.CONFIRMED, response.getStatus());

                verify(appointment).setAppointmentDateTime(newDateTime);
                verify(appointment).setAppointmentDurationMinutes(30);
                verify(appointmentRepository).save(appointment);
        }
}
