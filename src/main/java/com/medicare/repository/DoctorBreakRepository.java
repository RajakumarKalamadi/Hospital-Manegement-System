
package com.medicare.repository;

import com.medicare.entity.DoctorBreak;
import java.time.DayOfWeek;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorBreakRepository
        extends JpaRepository<DoctorBreak, Long> {

    void deleteByDoctorId(Long doctorId);

    List<DoctorBreak> findByDoctorId(Long doctorId);

    List<DoctorBreak> findByDoctorIdAndDayOfWeek(
            Long doctorId,
            DayOfWeek dayOfWeek
    );
}
