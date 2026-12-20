package com.primemart.repository;

import com.primemart.entity.RecentlyViewed;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RecentlyViewedRepository extends JpaRepository<RecentlyViewed, Long> {
    List<RecentlyViewed> findTop12ByCustomerIdOrderByViewedAtDesc(Long customerId);
    Optional<RecentlyViewed> findByCustomerIdAndProductId(Long customerId, Long productId);
}
