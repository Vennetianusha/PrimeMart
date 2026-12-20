package com.primemart.repository;

import com.primemart.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findByActiveTrueOrderByNameAsc();
    List<Supplier> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
}
