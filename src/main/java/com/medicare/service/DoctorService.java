
package com.medicare.service;

import com.medicare.dto.DoctorRequest;
import com.medicare.dto.DoctorResponse;
import com.medicare.dto.DoctorStatusRequest;
import com.medicare.entity.Department;
import com.medicare.entity.Doctor;
import com.medicare.entity.User;

import com.medicare.repository.DepartmentRepository;
import com.medicare.repository.DoctorRepository;
import com.medicare.repository.UserRepository;

import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import com.medicare.repository.AppointmentRepository;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final AppointmentRepository appointmentRepository;

public DoctorService(
        DoctorRepository doctorRepository,
        UserRepository userRepository,
        DepartmentRepository departmentRepository,
        AppointmentRepository appointmentRepository) {

    this.doctorRepository = doctorRepository;
    this.userRepository = userRepository;
    this.departmentRepository = departmentRepository;
    this.appointmentRepository = appointmentRepository;
}

    // Create doctor profile
    @Transactional
    public DoctorResponse createDoctor(DoctorRequest request) {

        if (doctorRepository.existsByUserId(request.getUserId())) {
            throw new DuplicateResourceException(
                    "Doctor profile already exists for this user"
            );
        }

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + request.getUserId()
                        )
                );

        if (!"DOCTOR".equalsIgnoreCase(user.getRole().getName())) {
            throw new IllegalArgumentException(
                    "Only users with DOCTOR role can have a doctor profile"
            );
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with ID: " + request.getDepartmentId()
                        )
                );

        Doctor doctor = new Doctor();

        doctor.setUser(user);
        doctor.setDepartment(department);
        doctor.setSpecialization(request.getSpecialization());
        doctor.setQualification(request.getQualification());
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setBio(request.getBio());
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setJoiningDate(request.getJoiningDate());

        Doctor savedDoctor = doctorRepository.save(doctor);

        return convertToResponse(savedDoctor);
    }

    // Get all doctors
    @Transactional(readOnly = true)
    public List<DoctorResponse> getAllDoctors() {

        return doctorRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }


    // Get doctor by ID
    @Transactional(readOnly = true)
    public DoctorResponse getDoctorById(Long id) {

        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with ID: " + id
                        )
                );

        return convertToResponse(doctor);
    }

    // Get doctor by user ID
    @Transactional(readOnly = true)
    public DoctorResponse getDoctorByUserId(Long userId) {

        Doctor doctor = doctorRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor profile not found for user ID: " + userId
                        )
                );

        return convertToResponse(doctor);
    }

    // Search doctors by specialization
    @Transactional(readOnly = true)
    public List<DoctorResponse> searchDoctorsBySpecialization(String specialization) {

        if (specialization == null || specialization.isBlank()) {
            throw new IllegalArgumentException(
                    "Specialization search value is required"
            );
        }

        return doctorRepository
                .findBySpecializationContainingIgnoreCase(specialization.trim())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Update doctor profile
    @Transactional
    public DoctorResponse updateDoctor(Long id, DoctorRequest request) {

        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with ID: " + id
                        )
                );

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with ID: " + request.getDepartmentId()
                        )
                );

        doctor.setDepartment(department);
        doctor.setSpecialization(request.getSpecialization());
        doctor.setQualification(request.getQualification());
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setBio(request.getBio());
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setJoiningDate(request.getJoiningDate());

        Doctor updatedDoctor = doctorRepository.save(doctor);

        return convertToResponse(updatedDoctor);
    }

    @Transactional
    public DoctorResponse updateAvailability(Long id, boolean available) {
        Doctor doctor = doctorRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Doctor not found with ID: " + id));
        doctor.setAvailable(available);
        return convertToResponse(doctorRepository.save(doctor));
    }

    // Convert Doctor entity into DoctorResponse DTO
    private DoctorResponse convertToResponse(Doctor doctor) {

        User user = doctor.getUser();
        Department department = doctor.getDepartment();

        return new DoctorResponse(
                doctor.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                department.getId(),
                department.getName(),
                doctor.getSpecialization(),
                doctor.getQualification(),
                doctor.getExperienceYears(),
                doctor.getBio(),
                doctor.getConsultationFee(),
                doctor.getJoiningDate(),
                doctor.isAvailable()
        );
    }

    // Delete doctor profile
        @Transactional
        public void deleteDoctor(Long id) {

                Doctor doctor = doctorRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Doctor not found with ID: " + id
                                )
                        );

                if (appointmentRepository.existsByDoctorId(id)) {
                        throw new DuplicateResourceException(
                                "Cannot delete doctor because appointments are associated with this doctor"
                        );
                }

                doctorRepository.delete(doctor);
        }
}
