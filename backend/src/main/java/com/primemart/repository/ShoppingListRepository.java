package com.primemart.repository;

import com.primemart.entity.ShoppingList;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShoppingListRepository extends JpaRepository<ShoppingList, Long> {
    List<ShoppingList> findByCustomerIdOrderByUpdatedAtDesc(Long customerId);
}
