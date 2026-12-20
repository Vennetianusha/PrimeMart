package com.primemart.repository;

import com.primemart.entity.ProductLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductLocationRepository extends JpaRepository<ProductLocation, Long> {
    List<ProductLocation> findByProductId(Long productId);
    Optional<ProductLocation> findFirstByProductIdAndIsPrimaryTrue(Long productId);
    Optional<ProductLocation> findByProductIdAndStoreLocationId(Long productId, Long storeLocationId);
}
