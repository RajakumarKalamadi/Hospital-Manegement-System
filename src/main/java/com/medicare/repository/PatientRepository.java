package com.medicare.repository;

import com.medicare.entity.Patient;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByUserId(Long userId);

    Optional<Patient> findByUserId(Long userId);

    @Query("select p from Patient p join p.user u where lower(u.email) = lower(:email)")
    Optional<Patient> findByUserIdFromEmail(@Param("email") String email);

    @Query("select u.email from Patient p join p.user u where u.id = :userId")
    Optional<String> findUserEmailByUserId(@Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Patient p WHERE p.id = :patientId")
    Optional<Patient> findByIdForUpdate(@Param("patientId") Long patientId);
}
