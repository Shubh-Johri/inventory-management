package com.shubh.inventory.controller;

import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.dto.StockRequest;
import com.shubh.inventory.exception.GlobalExceptionHandler;
import com.shubh.inventory.exception.InsufficientStockException;
import com.shubh.inventory.service.StockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class StockControllerTest {

    @Mock private StockService stockService;
    @InjectMocks private StockController stockController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(stockController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static Authentication login(String username, String role) {
        return new UsernamePasswordAuthenticationToken(
                username, "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void stockIn_passesTheLoggedInUsernameToTheService() throws Exception {
        ProductResponse response = new ProductResponse(
                1, "Mouse", "MOU-001", new BigDecimal("599.50"), 10, 5, null, false);
        when(stockService.stockIn(eq(1), any(StockRequest.class), eq("staff1"))).thenReturn(response);

        mockMvc.perform(post("/products/1/stock-in")
                        .principal(login("staff1", "STAFF"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":6,\"reason\":\"New delivery\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));

        verify(stockService).stockIn(eq(1), any(StockRequest.class), eq("staff1"));
    }

    @Test
    void stockIn_emptyBody_isRejectedBeforeTheServiceIsCalled() throws Exception {
        mockMvc.perform(post("/products/1/stock-in")
                        .principal(login("staff1", "STAFF"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("quantity"));

        verifyNoInteractions(stockService);
    }

    @Test
    void stockOut_notEnoughStock_returns409() throws Exception {
        when(stockService.stockOut(eq(1), any(StockRequest.class), eq("staff1")))
                .thenThrow(new InsufficientStockException(3, 4));

        mockMvc.perform(post("/products/1/stock-out")
                        .principal(login("staff1", "STAFF"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":4}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Insufficient stock: 3 available, 4 requested"));
    }
}