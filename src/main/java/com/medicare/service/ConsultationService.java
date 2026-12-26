package com.medicare.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.medicare.dto.ConsultationRequest;
import com.medicare.dto.ConsultationResponse;
import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;
import com.medicare.entity.Consultation;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.AppointmentRepository;
import com.medicare.repository.ConsultationRepository;

@Service
public class ConsultationService {
    private final ConsultationRepository consultationRepository;
    private final AppointmentRepository appointmentRepository;
    public ConsultationService(ConsultationRepository consultationRepository, AppointmentRepository appointmentRepository) {
        this.consultationRepository = consultationRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional
    public ConsultationResponse create(ConsultationRequest request) {
        Appointment appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("A consultation can be recorded only after appointment completion");
        }
        if (consultationRepository.existsByAppointmentId(appointment.getId())) {
            throw new DuplicateResourceException("A consultation already exists for this appointment");
        }
        Consultation consultation = new Consultation();
        consultation.setAppointment(appointment);
        consultation.setDiagnosis(request.getDiagnosis().trim());
        consultation.setNotes(request.getNotes());
        return toResponse(consultationRepository.save(consultation));
    }

    @Transactional(readOnly = true)
    public ConsultationResponse getByAppointment(Long appointmentId) {
        return consultationRepository.findByAppointmentId(appointmentId).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found for appointment"));
    }

    @Transactional(readOnly = true)
    public List<ConsultationResponse> getPatientHistory(Long patientId) {
        return consultationRepository.findByAppointmentPatientIdOrderByConsultationDateDesc(patientId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ConsultationResponse> getDoctorHistory(Long doctorId) {
        return consultationRepository.findByAppointmentDoctorIdOrderByConsultationDateDesc(doctorId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Long getAppointmentId(Long consultationId) {
        return consultationRepository.findById(consultationId)
                .map(consultation -> consultation.getAppointment().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
    }

    private ConsultationResponse toResponse(Consultation consultation) {
        Appointment appointment = consultation.getAppointment();
        return new ConsultationResponse(consultation.getId(), appointment.getId(),
                appointment.getPatient().getId(), appointment.getDoctor().getId(),
                consultation.getDiagnosis(), consultation.getNotes(), consultation.getConsultationDate());
    }
}
