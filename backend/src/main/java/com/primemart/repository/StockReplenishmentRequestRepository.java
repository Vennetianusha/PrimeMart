package com.primemart.repository;

import com.primemart.entity.StockReplenishmentRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockReplenishmentRequestRepository extends JpaRepository<StockReplenishmentRequest, Long> {
    List<StockReplenishmentRequest> findAllByOrderByCreatedAtDesc();
    List<StockReplenishmentRequest> findByStatusOrderByCreatedAtDesc(String status);
}
