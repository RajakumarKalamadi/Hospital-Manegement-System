
package com.medicare.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findByPatientIdOrderByAppointmentDateTimeDesc(
        Long patientId);

    List<Appointment> findByDoctorId(Long doctorId);

    long countByStatus(AppointmentStatus status);

    List<Appointment> findByStatusOrderByAppointmentDateTimeAsc(
        AppointmentStatus status);
    
    List<Appointment> findByAppointmentDateTimeBetweenOrderByAppointmentDateTimeAsc(
        LocalDateTime start,
        LocalDateTime end);
    boolean existsByPatientId(Long patientId);

    boolean existsByDoctorId(Long doctorId);

    boolean existsByIdAndPatientUserEmailIgnoreCase(Long id, String email);

    boolean existsByIdAndDoctorUserEmailIgnoreCase(Long id, String email);

    // Check whether doctor already has an appointment at this time
    boolean existsByDoctorIdAndAppointmentDateTimeAndStatusIn(
            Long doctorId,
            LocalDateTime appointmentDateTime,
            List<AppointmentStatus> statuses);

    // Check whether patient already has an appointment at this time
    boolean existsByPatientIdAndAppointmentDateTimeAndStatusIn(
            Long patientId,
            LocalDateTime appointmentDateTime,
            List<AppointmentStatus> statuses);

    // Retrieve appointments for a doctor within a date range
    List<Appointment> findByDoctorIdAndAppointmentDateTimeBetween(
            Long doctorId,
            LocalDateTime start,
            LocalDateTime end);

    List<Appointment> findByAppointmentDateTimeBetweenAndStatusIn(
            LocalDateTime start, LocalDateTime end, List<AppointmentStatus> statuses);

    // Retrieve appointments for a patient within a date range
    List<Appointment> findByPatientIdAndAppointmentDateTimeBetween(
            Long patientId,
            LocalDateTime start,
            LocalDateTime end);

    // Retrieve appointments by doctor and status
    List<Appointment> findByDoctorIdAndStatus(
            Long doctorId,
            AppointmentStatus status);

    // Retrieve appointments by patient and status
    List<Appointment> findByPatientIdAndStatus(
            Long patientId,
            AppointmentStatus status);


    @Query("""
    SELECT COUNT(a) > 0
    FROM Appointment a
    WHERE a.doctor.id = :doctorId
    AND a.status IN :statuses
    AND a.appointmentDateTime < :newEnd
    AND FUNCTION('TIMESTAMPADD', MINUTE, a.appointmentDurationMinutes, a.appointmentDateTime) > :newStart
    """)
    boolean existsDoctorAppointmentOverlap(
            @Param("doctorId") Long doctorId,
            @Param("newStart") LocalDateTime newStart,
            @Param("newEnd") LocalDateTime newEnd,
            @Param("statuses") List<AppointmentStatus> statuses
    );

    @Query("""
    SELECT COUNT(a) > 0
    FROM Appointment a
    WHERE a.patient.id = :patientId
    AND a.status IN :statuses
    AND a.appointmentDateTime < :newEnd
    AND FUNCTION('TIMESTAMPADD', MINUTE, a.appointmentDurationMinutes, a.appointmentDateTime) > :newStart
    """)
    boolean existsPatientAppointmentOverlap(
            @Param("patientId") Long patientId,
            @Param("newStart") LocalDateTime newStart,
            @Param("newEnd") LocalDateTime newEnd,
            @Param("statuses") List<AppointmentStatus> statuses
    );


        @Query("""
        SELECT COUNT(a) > 0
        FROM Appointment a
        WHERE a.doctor.id = :doctorId
        AND a.id <> :appointmentId
        AND a.status IN :statuses
        AND a.appointmentDateTime < :newEnd
        AND FUNCTION('TIMESTAMPADD', MINUTE,
                a.appointmentDurationMinutes, a.appointmentDateTime) > :newStart
        """)
        boolean existsDoctorAppointmentOverlapExcludingCurrent(
                @Param("doctorId") Long doctorId,
                @Param("appointmentId") Long appointmentId,
                @Param("newStart") LocalDateTime newStart,
                @Param("newEnd") LocalDateTime newEnd,
                @Param("statuses") List<AppointmentStatus> statuses
        );

        @Query("""
        SELECT COUNT(a) > 0
        FROM Appointment a
        WHERE a.patient.id = :patientId
        AND a.id <> :appointmentId
        AND a.status IN :statuses
        AND a.appointmentDateTime < :newEnd
        AND FUNCTION('TIMESTAMPADD', MINUTE,
                a.appointmentDurationMinutes, a.appointmentDateTime) > :newStart
        """)
        boolean existsPatientAppointmentOverlapExcludingCurrent(
                @Param("patientId") Long patientId,
                @Param("appointmentId") Long appointmentId,
                @Param("newStart") LocalDateTime newStart,
                @Param("newEnd") LocalDateTime newEnd,
                @Param("statuses") List<AppointmentStatus> statuses
        );
}
