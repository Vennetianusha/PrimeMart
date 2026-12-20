package com.primemart.repository;

import com.primemart.entity.ProductReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductReportRepository extends JpaRepository<ProductReport, Long> {
    List<ProductReport> findAllByOrderByCreatedAtDesc();
    List<ProductReport> findByStatusOrderByCreatedAtDesc(String status);
    long countByStatus(String status);
}
