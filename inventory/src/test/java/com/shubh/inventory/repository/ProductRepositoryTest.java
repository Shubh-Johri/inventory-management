package com.shubh.inventory.repository;

import com.shubh.inventory.model.Category;
import com.shubh.inventory.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional          // every test rolls back, so tests never affect each other
class ProductRepositoryTest {

    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;

    private Category category(String name) {
        Category c = new Category();
        c.setName(name);
        return categoryRepository.save(c);
    }

    private Product save(String name, String sku, int quantity, int reorderLevel, Category category) {
        Product p = new Product();
        p.setName(name);
        p.setSku(sku);
        p.setPrice(new BigDecimal("100.00"));
        p.setQuantity(quantity);
        p.setReorderLevel(reorderLevel);
        p.setCategory(category);
        return productRepository.save(p);
    }

    @Test
    void findLowStock_isStrictlyBelow_andLowestQuantityFirst() {
        save("Zebra", "T-1", 0, 2, null);
        save("Alpha", "T-2", 0, 3, null);
        save("Mouse", "T-3", 4, 10, null);
        save("Keyboard", "T-4", 5, 5, null);      // exactly at its level: not low

        List<String> names = productRepository.findLowStock().stream()
                .map(Product::getName).toList();

        assertEquals(List.of("Alpha", "Zebra", "Mouse"), names);
    }

    @Test
    void existsBySkuAndIdNot_ignoresTheProductItself() {
        Product laptop = save("Laptop", "LAP-001", 0, 3, null);

        assertFalse(productRepository.existsBySkuAndIdNot("LAP-001", laptop.getId()));
        assertTrue(productRepository.existsBySkuAndIdNot("LAP-001", laptop.getId() + 1));
    }

    @Test
    void searchByName_containsIgnoringCase_sortedByName() {
        save("Wireless Mouse", "T-1", 1, 1, null);
        save("Mouse Pad", "T-2", 1, 1, null);
        save("Keyboard", "T-3", 1, 1, null);

        List<String> names = productRepository.findByNameContainingIgnoreCaseOrderByNameAsc("MOUS")
                .stream().map(Product::getName).toList();

        assertEquals(List.of("Mouse Pad", "Wireless Mouse"), names);
    }

    @Test
    void searchByNameAndCategory_matchesTheCategoryNameIgnoringCase() {
        Category accessories = category("Accessories");
        Category electronics = category("Electronics");
        save("Wireless Mouse", "T-1", 1, 1, accessories);
        save("Gaming Mouse", "T-2", 1, 1, electronics);

        List<String> names = productRepository
                .findByNameContainingIgnoreCaseAndCategoryNameIgnoreCaseOrderByNameAsc("mouse", "accessories")
                .stream().map(Product::getName).toList();

        assertEquals(List.of("Wireless Mouse"), names);
    }

    @Test
    void duplicateSku_isStoppedByTheDatabaseItself() {
        save("Laptop", "LAP-001", 0, 3, null);

        assertThrows(DataIntegrityViolationException.class,
                () -> save("Another", "LAP-001", 0, 3, null));
    }
}