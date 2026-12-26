
package com.medicare.service;

import com.medicare.dto.UserRequest;
import com.medicare.dto.UserResponse;
import com.medicare.dto.RegisterRequest;
import com.medicare.dto.PasswordChangeRequest;
import com.medicare.entity.User;
import com.medicare.entity.Role;
import com.medicare.entity.Patient;
import com.medicare.repository.UserRepository;
import com.medicare.repository.RoleRepository;
import com.medicare.repository.PatientRepository;
import com.medicare.repository.DoctorRepository;
import com.medicare.repository.DoctorAvailabilityRepository;
import com.medicare.repository.DoctorBreakRepository;
import com.medicare.repository.NotificationRepository;
import com.medicare.repository.AuditLogRepository;
import com.medicare.repository.AppointmentRepository;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.BadCredentialsException;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final DoctorBreakRepository breakRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppointmentRepository appointmentRepository;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            PatientRepository patientRepository, DoctorRepository doctorRepository,
            DoctorAvailabilityRepository availabilityRepository, DoctorBreakRepository breakRepository,
            NotificationRepository notificationRepository, AuditLogRepository auditLogRepository,
            AppointmentRepository appointmentRepository) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.breakRepository = breakRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.appointmentRepository = appointmentRepository;
    }

   
    public UserResponse createUser(UserRequest request) {

        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required");
        }

        if (request.getFullName() == null || request.getFullName().isBlank()) {
            throw new IllegalArgumentException("Full name is required");
        }

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists!");
        }

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Role not found with ID: " + request.getRoleId()
                        )
                );

        User user = new User();

        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);

        User savedUser = userRepository.save(user);

        return convertToResponse(savedUser);
    }

    @Transactional
    public UserResponse registerPatient(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists!");
        }

        Role patientRole = roleRepository.findByNameIgnoreCase("PATIENT")
                .orElseThrow(() -> new IllegalStateException(
                        "PATIENT role is missing; create the role before accepting registrations"));

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(patientRole);
        User savedUser = userRepository.save(user);
        Patient patient = new Patient();
        patient.setUser(savedUser);
        patientRepository.save(patient);
        return convertToResponse(savedUser);
    }

    private UserResponse convertToResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getName(),
                user.isActive(),
                user.getCreatedAt()
        );
    }


    // Get all users
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get user by ID
    public UserResponse getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + id
                        )
                );

        return convertToResponse(user);
    }

    // Get user by email
    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }

        User user = userRepository.findByEmailIgnoreCase(
                email.trim()
        ).orElseThrow(() ->
                new ResourceNotFoundException(
                        "User not found with email: " + email
                )
        );

        return convertToResponse(user);
    }

    @Transactional
    public UserResponse updateActiveStatus(Long id, boolean active) {
        User user = userRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("User not found with ID: " + id));
        user.setActive(active);
        return convertToResponse(userRepository.save(user));
    }

    @Transactional
    public void changePassword(String email, PasswordChangeRequest request) {
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow(() ->
                new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new IllegalArgumentException("New password must be different from current password");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void deleteOwnAccount(String email) {
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow(() ->
                new ResourceNotFoundException("User not found"));
        permanentlyDelete(user);
    }

    @Transactional
    public void deleteAccountById(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() ->
                new ResourceNotFoundException("User not found with ID: " + userId));
        permanentlyDelete(user);
    }

    private void permanentlyDelete(User user) {
        if (!"PATIENT".equalsIgnoreCase(user.getRole().getName())
                && !"DOCTOR".equalsIgnoreCase(user.getRole().getName())) {
            throw new IllegalArgumentException("Only patient and doctor accounts can be deleted here");
        }
        Long userId = user.getId();
        if ("PATIENT".equalsIgnoreCase(user.getRole().getName())) {
            patientRepository.findByUserId(userId).ifPresent(patient -> {
                if (appointmentRepository.existsByPatientId(patient.getId())) {
                    throw new IllegalArgumentException(
                            "This account has appointment history. Deactivate it to keep the medical record.");
                }
                patientRepository.delete(patient);
            });
        } else {
            doctorRepository.findByUserId(userId).ifPresent(doctor -> {
                if (appointmentRepository.existsByDoctorId(doctor.getId())) {
                    throw new IllegalArgumentException(
                            "This account has appointment history. Deactivate it to keep the medical record.");
                }
                availabilityRepository.deleteByDoctorId(doctor.getId());
                breakRepository.deleteByDoctorId(doctor.getId());
                doctorRepository.delete(doctor);
            });
        }
        notificationRepository.deleteByUserId(userId);
        auditLogRepository.anonymizeUserReference(userId);
        userRepository.delete(user);
    }

    @Transactional
    public void deactivateOwnAccount(String email) {
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow(() ->
                new ResourceNotFoundException("User not found"));
        if (!"PATIENT".equalsIgnoreCase(user.getRole().getName())
                && !"DOCTOR".equalsIgnoreCase(user.getRole().getName())) {
            throw new IllegalArgumentException("Only patient and doctor accounts can be deactivated here");
        }
        user.setActive(false);
        userRepository.save(user);
    }
}
