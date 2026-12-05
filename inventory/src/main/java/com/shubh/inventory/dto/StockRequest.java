package com.shubh.inventory.dto;

public record StockRequest(
        Integer quantity,   // how many units move
        String reason,      // optional: "New delivery", "Sold", "Damaged"
        Integer userId      // TEMPORARY: comes from the login on Day 29
) { }