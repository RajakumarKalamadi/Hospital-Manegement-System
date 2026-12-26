package com.medicare.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.medicare.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceIdOrderByPaidAtDesc(Long invoiceId);
}
