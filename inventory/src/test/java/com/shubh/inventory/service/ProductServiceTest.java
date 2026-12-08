package com.shubh.inventory.service;

import com.shubh.inventory.dto.ProductRequest;
import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.exception.DuplicateSkuException;
import com.shubh.inventory.exception.InvalidProductException;
import com.shubh.inventory.exception.ProductInUseException;
import com.shubh.inventory.exception.ProductNotFoundException;
import com.shubh.inventory.model.Product;
import com.shubh.inventory.repository.CategoryRepository;
import com.shubh.inventory.repository.ProductRepository;
import com.shubh.inventory.repository.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.shubh.inventory.TestData.product;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private StockMovementRepository stockMovementRepository;

    @InjectMocks private ProductService productService;

    private ProductRequest request(String name, String sku, String price,
                                   Integer reorderLevel, Integer categoryId) {
        return new ProductRequest(name, sku, new BigDecimal(price), reorderLevel, categoryId);
    }

    // ---------- create ----------

    @Test
    void create_cleansInput_startsAtZero_andUsesDefaultReorderLevel() {
        when(productRepository.existsBySku("LAP-001")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = productService.create(
                request("  Laptop  ", "lap-001", "55000.00", null, null));

        assertEquals("Laptop", response.name());
        assertEquals("LAP-001", response.sku());
        assertEquals(0, response.quantity());          // stock only arrives through stock-in
        assertEquals(5, response.reorderLevel());      // the default
        assertNull(response.categoryName());

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertEquals(0, captor.getValue().getQuantity());
    }

    @Test
    void create_duplicateSku_isRejected_andNothingIsSaved() {
        when(productRepository.existsBySku("LAP-001")).thenReturn(true);

        DuplicateSkuException ex = assertThrows(DuplicateSkuException.class,
                () -> productService.create(request("Laptop", "lap-001", "55000", 3, null)));

        assertEquals("A product with SKU LAP-001 already exists", ex.getMessage());
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void create_unknownCategory_isRejected() {
        when(productRepository.existsBySku("LAP-001")).thenReturn(false);
        when(categoryRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(InvalidProductException.class,
                () -> productService.create(request("Laptop", "LAP-001", "55000", 3, 99)));

        verify(productRepository, never()).save(any(Product.class));
    }

    // ---------- update ----------

    @Test
    void update_keepingItsOwnSku_isAllowed_andNeverTouchesQuantity() {
        Product existing = product(1, "Laptop", "LAP-001", "55000.00", 7, 3);
        when(productRepository.findById(1)).thenReturn(Optional.of(existing));
        when(productRepository.existsBySkuAndIdNot("LAP-001", 1)).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = productService.update(1,
                request("Laptop Pro", "lap-001", "52000", 3, null));

        assertEquals("Laptop Pro", response.name());
        assertEquals(0, new BigDecimal("52000").compareTo(response.price()));   // compareTo, not equals (Day 24)
        assertEquals(7, response.quantity());                                    // unchanged
    }

    @Test
    void update_skuUsedByAnotherProduct_isRejected() {
        Product existing = product(1, "Laptop", "LAP-001", "55000.00", 7, 3);
        when(productRepository.findById(1)).thenReturn(Optional.of(existing));
        when(productRepository.existsBySkuAndIdNot("MOU-001", 1)).thenReturn(true);

        assertThrows(DuplicateSkuException.class,
                () -> productService.update(1, request("Laptop", "mou-001", "55000", 3, null)));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void update_missingProduct_throwsNotFound() {
        when(productRepository.findById(99)).thenReturn(Optional.empty());

        ProductNotFoundException ex = assertThrows(ProductNotFoundException.class,
                () -> productService.update(99, request("Laptop", "LAP-001", "55000", 3, null)));

        assertEquals("Product not found: 99", ex.getMessage());
    }

    // ---------- delete (rule 7) ----------

    @Test
    void delete_missingProduct_throwsNotFound() {
        when(productRepository.existsById(99)).thenReturn(false);

        assertThrows(ProductNotFoundException.class, () -> productService.delete(99));

        verify(productRepository, never()).deleteById(any());
    }

    @Test
    void delete_productWithStockHistory_isBlocked() {
        when(productRepository.existsById(1)).thenReturn(true);
        when(stockMovementRepository.existsByProductId(1)).thenReturn(true);

        assertThrows(ProductInUseException.class, () -> productService.delete(1));

        verify(productRepository, never()).deleteById(any());
    }

    @Test
    void delete_productWithoutHistory_isDeleted() {
        when(productRepository.existsById(2)).thenReturn(true);
        when(stockMovementRepository.existsByProductId(2)).thenReturn(false);

        productService.delete(2);

        verify(productRepository).deleteById(2);
    }

    // ---------- search (Day 27) ----------

    @Test
    void search_noFilters_usesTheNameOnlyQueryWithAnEmptyName() {
        when(productRepository.findByNameContainingIgnoreCaseOrderByNameAsc("")).thenReturn(List.of());

        List<ProductResponse> result = productService.search(null, null);

        assertTrue(result.isEmpty());          // no match is an empty list, not an error
        verify(productRepository, never())
                .findByNameContainingIgnoreCaseAndCategoryNameIgnoreCaseOrderByNameAsc(any(), any());
    }

    @Test
    void search_blankCategory_isTreatedAsNoCategory() {
        when(productRepository.findByNameContainingIgnoreCaseOrderByNameAsc("mouse")).thenReturn(List.of());

        productService.search("  mouse ", "   ");

        verify(productRepository).findByNameContainingIgnoreCaseOrderByNameAsc("mouse");
    }

    @Test
    void search_withNameAndCategory_trimsBothAndFlagsLowStock() {
        Product mouse = product(3, "Wireless Mouse", "MOU-001", "599.50", 4, 10);
        when(productRepository
                .findByNameContainingIgnoreCaseAndCategoryNameIgnoreCaseOrderByNameAsc("mouse", "Accessories"))
                .thenReturn(List.of(mouse));

        List<ProductResponse> result = productService.search(" mouse ", " Accessories ");

        assertEquals(1, result.size());
        assertEquals("MOU-001", result.get(0).sku());
        assertTrue(result.get(0).lowStock());            // 4 < 10
    }

    // ---------- getById ----------

    @Test
    void getById_missing_throwsNotFound() {
        when(productRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.getById(99));
    }
}