package com.shubh.inventory.dto;

import java.math.BigDecimal;

public record ProductRequest(
        String name,
        String sku,
        BigDecimal price,
        Integer reorderLevel,   // optional: null means "use the default"
        Integer categoryId      // optional
) { }