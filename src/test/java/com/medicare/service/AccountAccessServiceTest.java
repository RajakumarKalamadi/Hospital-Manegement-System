package com.medicare.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.Authentication;
import com.medicare.entity.Patient;
import com.medicare.repository.AppointmentRepository;
import com.medicare.repository.DoctorRepository;
import com.medicare.repository.PatientRepository;

@ExtendWith(MockitoExtension.class)
class AccountAccessServiceTest {
    @Mock PatientRepository patientRepository;
    @Mock DoctorRepository doctorRepository;
    @Mock AppointmentRepository appointmentRepository;
    @InjectMocks AccountAccessService accessService;

    @Test
    void patientCanAccessOwnProfile() {
        Patient patient = mock(Patient.class);
        when(patient.getId()).thenReturn(7L);
        when(patientRepository.findByUserIdFromEmail("patient@example.com"))
                .thenReturn(Optional.of(patient));
        assertDoesNotThrow(() -> accessService.assertPatientAccess(7L, auth("patient@example.com", "PATIENT")));
    }

    @Test
    void patientCannotAccessAnotherProfile() {
        Patient patient = mock(Patient.class);
        when(patient.getId()).thenReturn(7L);
        when(patientRepository.findByUserIdFromEmail("patient@example.com"))
                .thenReturn(Optional.of(patient));
        assertThrows(AccessDeniedException.class,
                () -> accessService.assertPatientAccess(8L, auth("patient@example.com", "PATIENT")));
    }

    @Test
    void doctorCannotReadAnotherDoctorsAppointment() {
        when(appointmentRepository.existsByIdAndDoctorUserEmailIgnoreCase(44L, "doctor@example.com"))
                .thenReturn(false);
        assertThrows(AccessDeniedException.class,
                () -> accessService.assertAppointmentDoctorAccess(44L, auth("doctor@example.com", "DOCTOR")));
    }

    private Authentication auth(String email, String role) {
        return UsernamePasswordAuthenticationToken.authenticated(email, "",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
