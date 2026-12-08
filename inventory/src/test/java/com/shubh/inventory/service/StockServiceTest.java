package com.shubh.inventory.service;

import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.dto.StockRequest;
import com.shubh.inventory.exception.InsufficientStockException;
import com.shubh.inventory.exception.InvalidStockRequestException;
import com.shubh.inventory.exception.ProductNotFoundException;
import com.shubh.inventory.model.MovementType;
import com.shubh.inventory.model.Product;
import com.shubh.inventory.model.Role;
import com.shubh.inventory.model.StockMovement;
import com.shubh.inventory.model.User;
import com.shubh.inventory.repository.ProductRepository;
import com.shubh.inventory.repository.StockMovementRepository;
import com.shubh.inventory.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.shubh.inventory.TestData.product;
import static com.shubh.inventory.TestData.user;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private StockMovementRepository stockMovementRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private StockService stockService;

    private final User staff = user(2, "staff1", Role.STAFF);

    private void givenLoggedInUserAndProduct(Product product) {
        when(userRepository.findByUsername("staff1")).thenReturn(Optional.of(staff));
        when(productRepository.findByIdForUpdate(product.getId())).thenReturn(Optional.of(product));
    }

    @Test
    void stockIn_increasesQuantity_andRecordsTheMovement() {
        Product mouse = product(1, "Mouse", "MOU-001", "599.50", 4, 10);
        givenLoggedInUserAndProduct(mouse);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = stockService.stockIn(1, new StockRequest(6, "  New delivery  "), "staff1");

        assertEquals(10, response.quantity());
        assertFalse(response.lowStock());            // 10 is exactly the reorder level: not low

        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(captor.capture());
        StockMovement saved = captor.getValue();
        assertEquals(MovementType.IN, saved.getType());
        assertEquals(6, saved.getQuantity());
        assertEquals("New delivery", saved.getReason());   // trimmed
        assertSame(staff, saved.getUser());                // comes from the login (Day 29)
        assertSame(mouse, saved.getProduct());
    }

    @Test
    void stockOut_allTheWayToZero_isAllowed() {
        Product mouse = product(1, "Mouse", "MOU-001", "599.50", 5, 10);
        givenLoggedInUserAndProduct(mouse);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = stockService.stockOut(1, new StockRequest(5, "Sold"), "staff1");

        assertEquals(0, response.quantity());
        assertTrue(response.lowStock());
        verify(stockMovementRepository).save(any(StockMovement.class));
    }

    @Test
    void stockOut_moreThanAvailable_isRejected_andChangesNothing() {
        Product mouse = product(1, "Mouse", "MOU-001", "599.50", 3, 10);
        givenLoggedInUserAndProduct(mouse);

        InsufficientStockException ex = assertThrows(InsufficientStockException.class,
                () -> stockService.stockOut(1, new StockRequest(4, null), "staff1"));

        assertEquals("Insufficient stock: 3 available, 4 requested", ex.getMessage());
        assertEquals(3, mouse.getQuantity());                                   // untouched
        verify(stockMovementRepository, never()).save(any(StockMovement.class)); // no history row
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void stockIn_pastTheMaximumInt_isRejected() {
        Product full = product(1, "Mouse", "MOU-001", "599.50", Integer.MAX_VALUE, 10);
        givenLoggedInUserAndProduct(full);

        assertThrows(InvalidStockRequestException.class,
                () -> stockService.stockIn(1, new StockRequest(1, null), "staff1"));

        assertEquals(Integer.MAX_VALUE, full.getQuantity());
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void stockIn_unknownProduct_throwsNotFound() {
        when(userRepository.findByUsername("staff1")).thenReturn(Optional.of(staff));
        when(productRepository.findByIdForUpdate(99)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> stockService.stockIn(99, new StockRequest(1, null), "staff1"));

        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void getMovements_unknownProduct_throwsNotFound() {
        when(productRepository.existsById(99)).thenReturn(false);

        assertThrows(ProductNotFoundException.class, () -> stockService.getMovements(99));
    }
}