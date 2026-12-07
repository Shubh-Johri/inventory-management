package com.shubh.inventory.controller;

import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.dto.StockMovementResponse;
import com.shubh.inventory.dto.StockRequest;
import com.shubh.inventory.service.StockService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/products/{productId}")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/stock-in")
    public ProductResponse stockIn(@PathVariable Integer productId,
                               @Valid @RequestBody StockRequest request,
                               Authentication authentication) {
        return stockService.stockIn(productId, request, authentication.getName());
    }

    @PostMapping("/stock-out")
    public ProductResponse stockOut(@PathVariable Integer productId,
                                @Valid @RequestBody StockRequest request,
                                Authentication authentication) {
        return stockService.stockOut(productId, request, authentication.getName());
    }

    @GetMapping("/movements")
    public List<StockMovementResponse> movements(@PathVariable Integer productId) {
        return stockService.getMovements(productId);
    }
}