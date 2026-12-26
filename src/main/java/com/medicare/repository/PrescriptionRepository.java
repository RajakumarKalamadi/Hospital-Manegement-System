package com.medicare.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.medicare.entity.Prescription;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByConsultationIdOrderByCreatedAtDesc(Long consultationId);
    List<Prescription> findByConsultationAppointmentPatientIdOrderByCreatedAtDesc(Long patientId);
    boolean existsByIdAndConsultationId(Long id, Long consultationId);
}
