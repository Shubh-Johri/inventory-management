package com.shubh.inventory.service;

import com.shubh.inventory.dto.ProductRequest;
import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.exception.DuplicateSkuException;
import com.shubh.inventory.exception.InvalidProductException;
import com.shubh.inventory.exception.ProductInUseException;
import com.shubh.inventory.exception.ProductNotFoundException;
import com.shubh.inventory.model.Category;
import com.shubh.inventory.model.Product;
import com.shubh.inventory.repository.CategoryRepository;
import com.shubh.inventory.repository.ProductRepository;
import com.shubh.inventory.repository.StockMovementRepository;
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
    private final StockMovementRepository stockMovementRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          StockMovementRepository stockMovementRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.stockMovementRepository = stockMovementRepository;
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
    public List<ProductResponse> search(String name, String category) {
        String nameFilter = (name == null) ? "" : name.trim();
        String categoryFilter = (category == null) ? "" : category.trim();

        List<Product> products;
        if (categoryFilter.isEmpty()) {
            products = productRepository.findByNameContainingIgnoreCaseOrderByNameAsc(nameFilter);
        } else {
            products = productRepository
                    .findByNameContainingIgnoreCaseAndCategoryNameIgnoreCaseOrderByNameAsc(
                           nameFilter, categoryFilter);
       }
        return toResponses(products);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStock() {
        return toResponses(productRepository.findLowStock());
    }

    private List<ProductResponse> toResponses(List<Product> products) {
        List<ProductResponse> result = new ArrayList<>();
        for (Product product : products) {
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

    @Transactional
    public ProductResponse update(Integer id, ProductRequest request) {
        validate(request);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuAndIdNot(sku, id)) {
            throw new DuplicateSkuException(sku);               // another product has this SKU
        }

        product.setName(request.name().trim());
        product.setSku(sku);
        product.setPrice(request.price());
        product.setReorderLevel(request.reorderLevel() == null
                ? DEFAULT_REORDER_LEVEL : request.reorderLevel());
        product.setCategory(findCategory(request.categoryId()));
        // quantity is deliberately NOT touched: only stock movements change it

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public void delete(Integer id) {
        if (!productRepository.existsById(id)) {
            throw new ProductNotFoundException(id);              // 404
        }
        if (stockMovementRepository.existsByProductId(id)) {
            throw new ProductInUseException(id);                 // 409: rule 7
        }
        productRepository.deleteById(id);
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