package com.medicare.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.medicare.dto.PrescriptionRequest;
import com.medicare.dto.PrescriptionResponse;
import com.medicare.entity.Consultation;
import com.medicare.entity.Prescription;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.ConsultationRepository;
import com.medicare.repository.PrescriptionRepository;

@Service
public class PrescriptionService {
    private final PrescriptionRepository prescriptionRepository;
    private final ConsultationRepository consultationRepository;
    public PrescriptionService(PrescriptionRepository prescriptionRepository, ConsultationRepository consultationRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.consultationRepository = consultationRepository;
    }

    @Transactional
    public PrescriptionResponse create(Long consultationId, PrescriptionRequest request) {
        Consultation consultation = consultationRepository.findById(consultationId)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        Prescription prescription = new Prescription();
        prescription.setConsultation(consultation);
        apply(prescription, request);
        return toResponse(prescriptionRepository.save(prescription));
    }

    @Transactional
    public PrescriptionResponse update(Long consultationId, Long id, PrescriptionRequest request) {
        if (!prescriptionRepository.existsByIdAndConsultationId(id, consultationId)) {
            throw new ResourceNotFoundException("Prescription not found for this consultation");
        }
        Prescription prescription = prescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        apply(prescription, request);
        return toResponse(prescriptionRepository.save(prescription));
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getByConsultation(Long consultationId) {
        if (!consultationRepository.existsById(consultationId)) {
            throw new ResourceNotFoundException("Consultation not found");
        }
        return prescriptionRepository.findByConsultationIdOrderByCreatedAtDesc(consultationId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getPatientHistory(Long patientId) {
        return prescriptionRepository.findByConsultationAppointmentPatientIdOrderByCreatedAtDesc(patientId)
                .stream().map(this::toResponse).toList();
    }

    private void apply(Prescription prescription, PrescriptionRequest request) {
        prescription.setMedicineName(request.getMedicineName().trim());
        prescription.setDosage(request.getDosage().trim());
        prescription.setDurationDays(request.getDurationDays());
        prescription.setInstructions(request.getInstructions());
    }

    private PrescriptionResponse toResponse(Prescription prescription) {
        Consultation consultation = prescription.getConsultation();
        return new PrescriptionResponse(prescription.getId(), consultation.getId(),
                consultation.getAppointment().getPatient().getId(),
                consultation.getAppointment().getDoctor().getId(), prescription.getMedicineName(),
                prescription.getDosage(), prescription.getDurationDays(), prescription.getInstructions(),
                prescription.getCreatedAt());
    }
}
