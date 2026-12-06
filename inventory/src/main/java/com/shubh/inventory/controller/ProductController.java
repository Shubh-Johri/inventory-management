package com.shubh.inventory.controller;

import com.shubh.inventory.dto.ProductRequest;
import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);   // 201
    }

    @GetMapping
    public List<ProductResponse> search(@RequestParam(required = false) String name,
                                        @RequestParam(required = false) String category) {
        return productService.search(name, category);
    }

    @GetMapping("/low-stock")
    public List<ProductResponse> lowStock() {
        return productService.getLowStock();
    }

    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Integer id) {
        return productService.getById(id);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Integer id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);          // 200
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();           // 204
    }
}