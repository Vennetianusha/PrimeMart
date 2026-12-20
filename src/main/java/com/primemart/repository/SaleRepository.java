package com.primemart.repository;

import com.primemart.entity.Sale;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    Optional<Sale> findByInvoiceNumber(String invoiceNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sale s WHERE s.id = :id")
    Optional<Sale> findByIdForUpdate(@Param("id") Long id);

    List<Sale> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Sale> findAllByOrderByCreatedAtDesc();
    List<Sale> findTop10ByOrderByCreatedAtDesc();

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.paymentStatus = 'SUCCESS'")
    long countSuccessfulSales();

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM Sale s WHERE s.paymentStatus = 'SUCCESS'")
    BigDecimal sumConfirmedRevenue();

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.paymentStatus = 'SUCCESS' AND s.createdAt >= :start")
    long countSuccessfulSalesSince(@Param("start") LocalDateTime start);

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM Sale s WHERE s.paymentStatus = 'SUCCESS' AND s.createdAt >= :start")
    BigDecimal sumRevenueSince(@Param("start") LocalDateTime start);

    @Query("SELECT s FROM Sale s WHERE s.paymentStatus = 'SUCCESS' AND s.createdAt >= :start ORDER BY s.createdAt ASC")
    List<Sale> findSuccessfulSalesSince(@Param("start") LocalDateTime start);
}
