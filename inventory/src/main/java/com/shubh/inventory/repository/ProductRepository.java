package com.shubh.inventory.repository;

import com.shubh.inventory.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Integer> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Integer id);
}