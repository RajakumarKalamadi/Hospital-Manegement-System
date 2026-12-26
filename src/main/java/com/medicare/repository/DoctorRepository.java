
package com.medicare.repository;

import com.medicare.entity.Doctor;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findBySpecializationContainingIgnoreCase(String specialization);

    boolean existsByUserId(Long userId);

    Optional<Doctor> findByUserId(Long userId);

    boolean existsByIdAndUserEmailIgnoreCase(Long id, String email);

    List<Doctor> findByDepartmentId(Long departmentId);

    @Query(value = "SELECT * FROM doctors WHERE id = :doctorId FOR UPDATE", nativeQuery = true)
    Optional<Doctor> findByIdForUpdate(@Param("doctorId") Long doctorId);
}
