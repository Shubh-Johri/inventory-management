package com.shubh.inventory.controller;

import com.shubh.inventory.dto.ProductRequest;
import com.shubh.inventory.dto.ProductResponse;
import com.shubh.inventory.exception.DuplicateSkuException;
import com.shubh.inventory.exception.GlobalExceptionHandler;
import com.shubh.inventory.exception.ProductNotFoundException;
import com.shubh.inventory.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    private static final String VALID_BODY =
            "{\"name\":\"Laptop\",\"sku\":\"lap-001\",\"price\":55000,\"reorderLevel\":3}";

    @Mock private ProductService productService;
    @InjectMocks private ProductController productController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(productController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ProductResponse laptop() {
        return new ProductResponse(1, "Laptop", "LAP-001", new BigDecimal("55000.00"), 0, 3, null, true);
    }

    @Test
    void create_validBody_returns201() throws Exception {
        when(productService.create(any(ProductRequest.class))).thenReturn(laptop());

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("LAP-001"))
                .andExpect(jsonPath("$.lowStock").value(true));
    }

    @Test
    void create_emptyBody_reportsAllFieldErrors_andNeverReachesTheService() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(3));

        verifyNoInteractions(productService);       // the "door check" stopped it
    }

    @Test
    void create_brokenJson_returns400() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"A\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
    }

    @Test
    void create_duplicateSku_returns409() throws Exception {
        when(productService.create(any(ProductRequest.class)))
                .thenThrow(new DuplicateSkuException("LAP-001"));

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A product with SKU LAP-001 already exists"));
    }

    @Test
    void getById_missing_returns404InTheStandardShape() throws Exception {
        when(productService.getById(99)).thenThrow(new ProductNotFoundException(99));

        mockMvc.perform(get("/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product not found: 99"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void getById_notANumber_returns400() throws Exception {
        String body = mockMvc.perform(get("/products/abc"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("abc"));
    }

    @Test
    void search_passesTheQueryParametersToTheService() throws Exception {
        when(productService.search("mouse", "Accessories")).thenReturn(List.of(laptop()));

        mockMvc.perform(get("/products").param("name", "mouse").param("category", "Accessories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(productService).search("mouse", "Accessories");
    }

    @Test
    void search_withoutParameters_passesNulls() throws Exception {
        when(productService.search(null, null)).thenReturn(List.of());

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void lowStock_isNotMistakenForAnId() throws Exception {
        when(productService.getLowStock()).thenReturn(List.of(laptop()));

        mockMvc.perform(get("/products/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("LAP-001"));

        verify(productService, never()).getById(any());
    }

    @Test
    void delete_success_returns204() throws Exception {
        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isNoContent());

        verify(productService).delete(1);
    }

    @Test
    void unexpectedBug_returns500_withoutLeakingDetails() throws Exception {
        when(productService.getById(1)).thenThrow(new IllegalStateException("secret internal detail"));

        String body = mockMvc.perform(get("/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
                .andReturn().getResponse().getContentAsString();

        assertFalse(body.contains("secret"));
    }
}