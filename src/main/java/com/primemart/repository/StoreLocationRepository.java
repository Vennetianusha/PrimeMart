package com.primemart.repository;

import com.primemart.entity.StoreLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StoreLocationRepository extends JpaRepository<StoreLocation, Long> {
    List<StoreLocation> findByActiveTrueOrderByFloorNameAscAisleCodeAsc();
    Optional<StoreLocation> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
