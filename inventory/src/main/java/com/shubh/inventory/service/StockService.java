package com.shubh.inventory.service;

import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.dto.StockMovementResponse;
import com.shubh.inventory.dto.StockRequest;
import com.shubh.inventory.exception.InsufficientStockException;
import com.shubh.inventory.exception.InvalidStockRequestException;
import com.shubh.inventory.exception.ProductNotFoundException;
import com.shubh.inventory.model.MovementType;
import com.shubh.inventory.model.Product;
import com.shubh.inventory.model.StockMovement;
import com.shubh.inventory.model.User;
import com.shubh.inventory.repository.ProductRepository;
import com.shubh.inventory.repository.StockMovementRepository;
import com.shubh.inventory.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class StockService {

    private static final int MAX_REASON_LENGTH = 100;

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;

    public StockService(ProductRepository productRepository,
                        StockMovementRepository stockMovementRepository,
                        UserRepository userRepository) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProductResponse stockIn(Integer productId, StockRequest request) {
        return applyMovement(productId, request, MovementType.IN);
    }

    @Transactional
    public ProductResponse stockOut(Integer productId, StockRequest request) {
        return applyMovement(productId, request, MovementType.OUT);
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getMovements(Integer productId) {
        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException(productId);
        }
        List<StockMovementResponse> result = new ArrayList<>();
        for (StockMovement m : stockMovementRepository
                .findByProductIdOrderByCreatedAtDescIdDesc(productId)) {
            result.add(StockMovementResponse.from(m));
        }
        return result;
    }

    private ProductResponse applyMovement(Integer productId, StockRequest request, MovementType type) {
        validate(request);

        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new InvalidStockRequestException("User not found: " + request.userId()));

        // lock this product's row until the transaction ends
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));

        // work in long so a huge number can't silently wrap around (Day 2)
        long newQuantity = (type == MovementType.IN)
                ? (long) product.getQuantity() + request.quantity()
                : (long) product.getQuantity() - request.quantity();

        if (newQuantity < 0) {
            throw new InsufficientStockException(product.getQuantity(), request.quantity());   // rule 3
        }
        if (newQuantity > Integer.MAX_VALUE) {
            throw new InvalidStockRequestException("Stock would exceed the maximum allowed quantity");
        }

        product.setQuantity((int) newQuantity);

        StockMovement movement = new StockMovement();       // rule 4: every change leaves a record
        movement.setProduct(product);
        movement.setUser(user);
        movement.setType(type);
        movement.setQuantity(request.quantity());
        movement.setReason(cleanReason(request.reason()));
        stockMovementRepository.save(movement);

        return ProductResponse.from(productRepository.save(product));
    }

    private String cleanReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        return reason.trim();
    }

    private void validate(StockRequest r) {
        if (r.quantity() == null || r.quantity() <= 0) {
            throw new InvalidStockRequestException("Quantity must be greater than 0");
        }
        if (r.userId() == null) {
            throw new InvalidStockRequestException("userId is required");
        }
        if (r.reason() != null && r.reason().trim().length() > MAX_REASON_LENGTH) {
            throw new InvalidStockRequestException(
                    "Reason must be at most " + MAX_REASON_LENGTH + " characters");
        }
    }
}