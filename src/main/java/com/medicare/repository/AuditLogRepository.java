package com.medicare.repository;

import com.medicare.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Modifying
    @Query("update AuditLog a set a.user = null where a.user.id = :userId")
    void anonymizeUserReference(@Param("userId") Long userId);
}
