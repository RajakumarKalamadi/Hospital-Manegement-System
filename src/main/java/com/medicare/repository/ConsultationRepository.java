package com.medicare.repository;

import com.medicare.entity.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {
    Optional<Consultation> findByAppointmentId(Long appointmentId);
    boolean existsByAppointmentId(Long appointmentId);
    List<Consultation> findByAppointmentPatientIdOrderByConsultationDateDesc(Long patientId);
    List<Consultation> findByAppointmentDoctorIdOrderByConsultationDateDesc(Long doctorId);
}
