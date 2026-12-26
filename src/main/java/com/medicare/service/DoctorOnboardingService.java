package com.medicare.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medicare.dto.DoctorOnboardingRequest;
import com.medicare.dto.DoctorRequest;
import com.medicare.dto.DoctorResponse;
import com.medicare.dto.DoctorAvailabilityRequest;
import com.medicare.dto.UserRequest;
import com.medicare.entity.Department;
import com.medicare.entity.Role;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.DepartmentRepository;
import com.medicare.repository.RoleRepository;

@Service
public class DoctorOnboardingService {
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final UserService userService;
    private final DoctorService doctorService;
    private final DoctorAvailabilityService availabilityService;

    public DoctorOnboardingService(RoleRepository roleRepository, DepartmentRepository departmentRepository,
            UserService userService,
            DoctorService doctorService, DoctorAvailabilityService availabilityService) {
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.userService = userService;
        this.doctorService = doctorService;
        this.availabilityService = availabilityService;
    }

    @Transactional
    public DoctorResponse onboard(DoctorOnboardingRequest request) {
        Role doctorRole = roleRepository.findByNameIgnoreCase("DOCTOR")
                .orElseThrow(() -> new ResourceNotFoundException("DOCTOR role is not configured"));

        Department department;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Department not found with ID: " + request.getDepartmentId()));
        } else {
            if (request.getDepartmentName() == null || request.getDepartmentName().isBlank()) {
                throw new IllegalArgumentException("Select a department or enter a new department name");
            }
            String departmentName = request.getDepartmentName().trim();
            department = departmentRepository.findByNameIgnoreCase(departmentName)
                    .orElseGet(() -> departmentRepository.save(new Department(departmentName, null)));
        }

        UserRequest userRequest = new UserRequest();
        userRequest.setFullName(request.getFullName());
        userRequest.setEmail(request.getEmail());
        userRequest.setPassword(request.getPassword());
        userRequest.setRoleId(doctorRole.getId());
        var user = userService.createUser(userRequest);

        DoctorRequest doctorRequest = new DoctorRequest();
        doctorRequest.setUserId(user.getId());
        doctorRequest.setDepartmentId(department.getId());
        doctorRequest.setSpecialization(request.getSpecialization());
        doctorRequest.setQualification(request.getQualification());
        doctorRequest.setExperienceYears(request.getExperienceYears());
        doctorRequest.setBio(request.getBio());
        doctorRequest.setConsultationFee(request.getConsultationFee());
        doctorRequest.setJoiningDate(request.getJoiningDate());
        DoctorResponse doctor = doctorService.createDoctor(doctorRequest);
        for (var day : request.getAvailableDays()) {
            DoctorAvailabilityRequest availabilityRequest = new DoctorAvailabilityRequest();
            availabilityRequest.setDoctorId(doctor.getId());
            availabilityRequest.setDayOfWeek(day);
            availabilityRequest.setStartTime(request.getStartTime());
            availabilityRequest.setEndTime(request.getEndTime());
            availabilityRequest.setAppointmentDurationMinutes(request.getAppointmentDurationMinutes());
            availabilityService.createAvailability(availabilityRequest);
        }
        return doctor;
    }
}
