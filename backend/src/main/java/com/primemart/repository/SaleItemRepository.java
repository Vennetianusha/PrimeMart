package com.primemart.repository;

import com.primemart.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {
    @Query("""
        SELECT si.product.id, si.productName, SUM(si.quantity), SUM(si.lineTotal)
        FROM SaleItem si
        JOIN si.sale s
        WHERE s.paymentStatus = 'SUCCESS'
        GROUP BY si.product.id, si.productName
        ORDER BY SUM(si.quantity) DESC
    """)
    List<Object[]> findTopSellingProducts();

    @Query("""
        SELECT si.product.category.name, SUM(si.lineTotal), SUM(si.quantity)
        FROM SaleItem si
        JOIN si.sale s
        WHERE s.paymentStatus = 'SUCCESS'
        GROUP BY si.product.category.name
        ORDER BY SUM(si.lineTotal) DESC
    """)
    List<Object[]> findCategoryWiseSales();
}
