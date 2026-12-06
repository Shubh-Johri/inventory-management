package com.shubh.inventory.repository;

import com.shubh.inventory.model.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Integer> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Integer id);

    // search by name only
    @EntityGraph(attributePaths = "category")
    List<Product> findByNameContainingIgnoreCaseOrderByNameAsc(String name);

    // search by name and category name
    @EntityGraph(attributePaths = "category")
    List<Product> findByNameContainingIgnoreCaseAndCategoryNameIgnoreCaseOrderByNameAsc(
            String name, String categoryName);

    // rule 5 from DESIGN.md: low stock means quantity < reorderLevel
    @Query("select p from Product p left join fetch p.category "
            + "where p.quantity < p.reorderLevel "
            + "order by p.quantity asc, p.name asc")
    List<Product> findLowStock();
}