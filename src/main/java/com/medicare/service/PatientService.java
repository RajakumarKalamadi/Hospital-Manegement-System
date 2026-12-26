package com.medicare.service;

import com.medicare.dto.PatientRequest;
import com.medicare.dto.PatientResponse;
import com.medicare.entity.Patient;
import com.medicare.entity.User;
import com.medicare.repository.PatientRepository;
import com.medicare.repository.UserRepository;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.medicare.dto.PatientUpdateRequest;
import java.util.List;
import com.medicare.repository.AppointmentRepository;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;

public PatientService(
        PatientRepository patientRepository,
        UserRepository userRepository,
        AppointmentRepository appointmentRepository) {

    this.patientRepository = patientRepository;
    this.userRepository = userRepository;
    this.appointmentRepository = appointmentRepository;
}

    // Create patient profile
    @Transactional
    public PatientResponse createPatient(PatientRequest request) {

        if (request.getUserId() == null) {
            throw new IllegalArgumentException("User ID is required");
        }

        if (patientRepository.existsByUserId(request.getUserId())) {
            throw new DuplicateResourceException(
                    "Patient profile already exists for this user!"
            );
        }

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + request.getUserId()
                        )
                );

        if (!"PATIENT".equalsIgnoreCase(user.getRole().getName())) {
            throw new IllegalArgumentException(
                    "Only users with PATIENT role can have a patient profile"
            );
        }

        Patient patient = new Patient();

        patient.setUser(user);
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setBloodGroup(request.getBloodGroup());
        patient.setPhone(request.getPhone());
        patient.setAddress(request.getAddress());

        Patient savedPatient = patientRepository.save(patient);

        return convertToResponse(savedPatient);
    }

    // Get all patients
    @Transactional(readOnly = true)
    public List<PatientResponse> getAllPatients() {

        return patientRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get patient by ID
    @Transactional(readOnly = true)
    public PatientResponse getPatientById(Long id) {

        Patient patient = patientRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient not found with ID: " + id
                        )
                );

        return convertToResponse(patient);
    }

    // Get patient by user ID
    @Transactional(readOnly = true)
    public PatientResponse getPatientByUserId(Long userId) {

        Patient patient = patientRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient profile not found for user ID: " + userId
                        )
                );

        return convertToResponse(patient);
    }

    // Convert Patient entity into PatientResponse DTO
    private PatientResponse convertToResponse(Patient patient) {

        User user = patient.getUser();

        return new PatientResponse(
                patient.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                patient.getDateOfBirth(),
                patient.getGender(),
                patient.getBloodGroup(),
                patient.getPhone(),
                patient.getAddress(),
                user.getCreatedAt()
        );
    }


    @Transactional
    public PatientResponse updatePatient(
            Long id,
            PatientUpdateRequest request) {

        Patient patient = patientRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient not found with ID: " + id
                        )
                );

        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setBloodGroup(request.getBloodGroup());
        patient.setPhone(request.getPhone());
        patient.setAddress(request.getAddress());

        Patient updatedPatient = patientRepository.save(patient);

        return convertToResponse(updatedPatient);
    }

    // Delete patient profile
        @Transactional
        public void deletePatient(Long id) {

                Patient patient = patientRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Patient not found with ID: " + id
                                )
                        );

                if (appointmentRepository.existsByPatientId(id)) {
                        throw new DuplicateResourceException(
                                "Cannot delete patient because appointments are associated with this patient"
                        );
                }

                patientRepository.delete(patient);
        }
}
