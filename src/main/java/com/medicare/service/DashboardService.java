package com.medicare.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.medicare.dto.AdminDashboardResponse;
import com.medicare.dto.AppointmentResponse;
import com.medicare.dto.PersonalDashboardResponse;
import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;
import com.medicare.repository.AppointmentRepository;
import com.medicare.repository.DoctorRepository;
import com.medicare.repository.PatientRepository;
import com.medicare.repository.UserRepository;

@Service
public class DashboardService {
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public DashboardService(UserRepository userRepository, PatientRepository patientRepository,
            DoctorRepository doctorRepository, AppointmentRepository appointmentRepository) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse adminSummary() {
        return new AdminDashboardResponse(userRepository.count(), patientRepository.count(),
                doctorRepository.count(), appointmentRepository.count(),
                appointmentRepository.countByStatus(AppointmentStatus.PENDING),
                appointmentRepository.countByStatus(AppointmentStatus.CONFIRMED),
                appointmentRepository.countByStatus(AppointmentStatus.COMPLETED));
    }

    @Transactional(readOnly = true)
    public PersonalDashboardResponse patientSummary(Long patientId) {
        return summary(appointmentRepository.findByPatientId(patientId));
    }

    @Transactional(readOnly = true)
    public PersonalDashboardResponse doctorSummary(Long doctorId) {
        return summary(appointmentRepository.findByDoctorId(doctorId));
    }

    private PersonalDashboardResponse summary(List<Appointment> appointments) {
        LocalDateTime now = LocalDateTime.now();
        List<AppointmentResponse> upcoming = appointments.stream()
                .filter(appointment -> appointment.getAppointmentDateTime().isAfter(now))
                .filter(appointment -> appointment.getStatus() == AppointmentStatus.PENDING
                        || appointment.getStatus() == AppointmentStatus.CONFIRMED)
                .sorted(Comparator.comparing(Appointment::getAppointmentDateTime))
                .limit(5).map(this::toResponse).toList();
        long completed = appointments.stream()
                .filter(appointment -> appointment.getStatus() == AppointmentStatus.COMPLETED).count();
        return new PersonalDashboardResponse(appointments.size(), upcoming.size(), completed, upcoming);
    }

    private AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(appointment.getId(), appointment.getPatient().getId(),
                appointment.getPatient().getUser().getFullName(), appointment.getDoctor().getId(),
                appointment.getDoctor().getUser().getFullName(), appointment.getAppointmentDateTime(),
                appointment.getReason(), appointment.getStatus(), appointment.getCreatedAt());
    }
}
