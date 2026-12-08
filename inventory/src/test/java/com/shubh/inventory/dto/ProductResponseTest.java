package com.shubh.inventory.dto;

import com.shubh.inventory.model.Category;
import com.shubh.inventory.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.shubh.inventory.TestData.product;
import static org.junit.jupiter.api.Assertions.*;

class ProductResponseTest {

    @ParameterizedTest(name = "quantity {0}, reorder level {1} -> lowStock {2}")
    @CsvSource({
            "0, 3, true",
            "2, 3, true",
            "3, 3, false",     // exactly at the level: NOT low
            "4, 3, false",
            "0, 0, false"
    })
    void lowStock_isTrueOnlyWhenQuantityIsStrictlyBelowTheReorderLevel(
            int quantity, int reorderLevel, boolean expected) {
        Product p = product(1, "Item", "ITM-1", "10.00", quantity, reorderLevel);

        assertEquals(expected, ProductResponse.from(p).lowStock());
    }

    @Test
    void categoryName_isNull_whenTheProductHasNoCategory() {
        Product p = product(1, "Item", "ITM-1", "10.00", 1, 1);

        assertNull(ProductResponse.from(p).categoryName());
    }

    @Test
    void categoryName_isCopied_whenTheProductHasACategory() {
        Product p = product(1, "Item", "ITM-1", "10.00", 1, 1);
        Category accessories = new Category();
        accessories.setName("Accessories");
        p.setCategory(accessories);

        assertEquals("Accessories", ProductResponse.from(p).categoryName());
    }
}