package com.shubh.inventory.dto;

import com.shubh.inventory.model.MovementType;
import com.shubh.inventory.model.StockMovement;

import java.time.LocalDateTime;

public record StockMovementResponse(
        Integer id,
        Integer productId,
        MovementType type,
        int quantity,
        String reason,
        String username,
        LocalDateTime createdAt
) {
    public static StockMovementResponse from(StockMovement m) {
        return new StockMovementResponse(
                m.getId(), m.getProduct().getId(), m.getType(), m.getQuantity(),
                m.getReason(), m.getUser().getUsername(), m.getCreatedAt());
    }
}