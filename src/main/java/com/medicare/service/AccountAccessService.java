package com.medicare.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import com.medicare.repository.AppointmentRepository;
import com.medicare.repository.DoctorRepository;
import com.medicare.repository.PatientRepository;

@Service
public class AccountAccessService {

    private static final SimpleGrantedAuthority ADMIN = new SimpleGrantedAuthority("ROLE_ADMIN");

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public AccountAccessService(PatientRepository patientRepository,
            DoctorRepository doctorRepository, AppointmentRepository appointmentRepository) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public void assertPatientAccess(Long patientId, Authentication authentication) {
        if (isAdmin(authentication)) return;
        boolean ownsProfile = patientRepository.findByUserIdFromEmail(authentication.getName())
                .filter(patient -> patient.getId().equals(patientId)).isPresent();
        denyUnless(ownsProfile);
    }

    public void assertPatientUserAccess(Long userId, Authentication authentication) {
        if (isAdmin(authentication)) return;
        denyUnless(authentication.getName().equalsIgnoreCase(
                patientRepository.findUserEmailByUserId(userId).orElse("")));
    }

    public void assertDoctorAccess(Long doctorId, Authentication authentication) {
        if (isAdmin(authentication)) return;
        denyUnless(doctorRepository.existsByIdAndUserEmailIgnoreCase(doctorId, authentication.getName()));
    }

    public void assertAppointmentPatientAccess(Long appointmentId, Authentication authentication) {
        if (isAdmin(authentication)) return;
        denyUnless(appointmentRepository.existsByIdAndPatientUserEmailIgnoreCase(
                appointmentId, authentication.getName()));
    }

    public void assertAppointmentDoctorAccess(Long appointmentId, Authentication authentication) {
        if (isAdmin(authentication)) return;
        denyUnless(appointmentRepository.existsByIdAndDoctorUserEmailIgnoreCase(
                appointmentId, authentication.getName()));
    }

    public void assertAppointmentParticipantAccess(Long appointmentId, Authentication authentication) {
        if (isAdmin(authentication)) return;
        boolean patient = appointmentRepository.existsByIdAndPatientUserEmailIgnoreCase(
                appointmentId, authentication.getName());
        boolean doctor = appointmentRepository.existsByIdAndDoctorUserEmailIgnoreCase(
                appointmentId, authentication.getName());
        denyUnless(patient || doctor);
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().contains(ADMIN);
    }

    private void denyUnless(boolean allowed) {
        if (!allowed) throw new AccessDeniedException("You do not have access to this resource");
    }
}
