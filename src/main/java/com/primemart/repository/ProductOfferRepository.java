package com.primemart.repository;

import com.primemart.entity.ProductOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface ProductOfferRepository extends JpaRepository<ProductOffer, Long> {
    List<ProductOffer> findAllByOrderByEndDateDesc();

    @Query("""
        SELECT o FROM ProductOffer o
        WHERE o.active = true AND o.startDate <= :today AND o.endDate >= :today
        ORDER BY o.discountPercent DESC
    """)
    List<ProductOffer> findActiveOffersOn(@Param("today") LocalDate today);

    @Query("""
        SELECT o FROM ProductOffer o
        WHERE o.product.id = :productId AND o.active = true
          AND o.startDate <= :today AND o.endDate >= :today
        ORDER BY o.discountPercent DESC
    """)
    List<ProductOffer> findActiveOffersForProduct(@Param("productId") Long productId, @Param("today") LocalDate today);
}
