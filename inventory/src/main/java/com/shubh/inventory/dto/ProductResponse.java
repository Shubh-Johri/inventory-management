package com.shubh.inventory.dto;

import com.shubh.inventory.model.Product;
import java.math.BigDecimal;

public record ProductResponse(
        Integer id,
        String name,
        String sku,
        BigDecimal price,
        int quantity,
        int reorderLevel,
        String categoryName,
        boolean lowStock
) {
    public static ProductResponse from(Product p) {
        String categoryName = (p.getCategory() == null) ? null : p.getCategory().getName();
        boolean lowStock = p.getQuantity() < p.getReorderLevel();   // rule 5
        return new ProductResponse(
                p.getId(), p.getName(), p.getSku(), p.getPrice(),
                p.getQuantity(), p.getReorderLevel(), categoryName, lowStock);
    }
}