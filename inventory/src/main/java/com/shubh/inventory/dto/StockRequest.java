package com.shubh.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StockRequest(

        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be greater than 0")
        Integer quantity,

        @Size(max = 100, message = "Reason must be at most 100 characters")
        String reason,             // optional

        @NotNull(message = "userId is required")
        Integer userId             // TEMPORARY: comes from the login on Day 29
) { }