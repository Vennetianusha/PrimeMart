package com.primemart.repository;

import com.primemart.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByTransactionRef(String transactionRef);
    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);
    List<PaymentTransaction> findBySaleIdOrderByCreatedAtDesc(Long saleId);
    boolean existsBySaleIdAndStatus(Long saleId, String status);
}
