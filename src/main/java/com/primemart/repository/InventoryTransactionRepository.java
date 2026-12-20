package com.primemart.repository;

import com.primemart.entity.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findAllByOrderByCreatedAtDesc();
    List<InventoryTransaction> findByProductIdOrderByCreatedAtDesc(Long productId);
    boolean existsByReferenceTypeAndReferenceIdAndTransactionType(String referenceType, Long referenceId, String transactionType);
}
