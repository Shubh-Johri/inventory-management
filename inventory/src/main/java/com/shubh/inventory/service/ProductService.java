package com.shubh.inventory.service;

import com.shubh.inventory.dto.ProductRequest;
import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.exception.DuplicateSkuException;
import com.shubh.inventory.exception.InvalidProductException;
import com.shubh.inventory.exception.ProductNotFoundException;
import com.shubh.inventory.model.Category;
import com.shubh.inventory.model.Product;
import com.shubh.inventory.repository.CategoryRepository;
import com.shubh.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {

    private static final int DEFAULT_REORDER_LEVEL = 5;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository) {   // Day 18: DI
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        validate(request);

        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySku(sku)) {
            throw new DuplicateSkuException(sku);
        }

        Product product = new Product();
        product.setName(request.name().trim());
        product.setSku(sku);
        product.setPrice(request.price());
        product.setQuantity(0);                                   // stock arrives via stock-in (Day 26)
        product.setReorderLevel(request.reorderLevel() == null
                ? DEFAULT_REORDER_LEVEL : request.reorderLevel());
        product.setCategory(findCategory(request.categoryId()));

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAll() {
        List<ProductResponse> result = new ArrayList<>();
        for (Product product : productRepository.findAll()) {
            result.add(ProductResponse.from(product));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Integer id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return ProductResponse.from(product);
    }

    private Category findCategory(Integer categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new InvalidProductException("Category not found: " + categoryId));
    }

    private void validate(ProductRequest r) {
        if (r.name() == null || r.name().isBlank()) {
            throw new InvalidProductException("Name is required");
        }
        if (r.name().trim().length() > 100) {
            throw new InvalidProductException("Name must be at most 100 characters");
        }
        if (r.sku() == null || r.sku().isBlank()) {
            throw new InvalidProductException("SKU is required");
        }
        if (r.sku().trim().length() > 30) {
            throw new InvalidProductException("SKU must be at most 30 characters");
        }
        if (r.price() == null || r.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProductException("Price must be greater than 0");
        }
        if (r.price().stripTrailingZeros().scale() > 2) {
            throw new InvalidProductException("Price can have at most 2 decimal places");
        }
        if (r.reorderLevel() != null && r.reorderLevel() < 0) {
            throw new InvalidProductException("Reorder level cannot be negative");
        }
    }
}