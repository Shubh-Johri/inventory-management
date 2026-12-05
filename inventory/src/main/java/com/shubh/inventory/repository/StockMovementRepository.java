package com.shubh.inventory.repository;

import com.shubh.inventory.model.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Integer> {

    boolean existsByProductId(Integer productId);
}