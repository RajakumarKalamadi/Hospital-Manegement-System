package com.medicare.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.medicare.entity.PasswordResetCode;

public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, Long> {
    Optional<PasswordResetCode> findByUserId(Long userId);
}
