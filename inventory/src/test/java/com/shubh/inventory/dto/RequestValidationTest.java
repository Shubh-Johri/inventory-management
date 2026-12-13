package com.shubh.inventory.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static <T> Set<String> messagesFor(T request) {
        Set<String> messages = new HashSet<>();
        for (ConstraintViolation<T> violation : validator.validate(request)) {
            messages.add(violation.getMessage());
        }
        return messages;
    }

    private static ProductRequest product(String name, String sku, String price, Integer reorderLevel) {
        BigDecimal p = (price == null) ? null : new BigDecimal(price);
        return new ProductRequest(name, sku, p, reorderLevel, null);
    }

    // ---------- ProductRequest ----------

    @Test
    void validProductRequest_hasNoViolations() {
        assertTrue(messagesFor(product("Laptop", "LAP-001", "55000.00", 3)).isEmpty());
    }

    @Test
    void emptyProductRequest_reportsEveryRequiredFieldAtOnce() {
        assertEquals(
                Set.of("Name is required", "SKU is required", "Price is required"),
                messagesFor(product(null, null, null, null)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.01"})
    void nonPositivePrice_isRejected(String price) {
        assertTrue(messagesFor(product("Laptop", "LAP-001", price, 3))
                .contains("Price must be greater than 0"));
    }

    @Test
    void priceWithThreeDecimals_isRejected() {
        assertTrue(messagesFor(product("Laptop", "LAP-001", "10.999", 3))
                .contains("Price can have at most 8 digits before and 2 after the decimal point"));
    }

    @Test
    void priceAtTheLimit_isAccepted_butNineDigitsBeforeThePointIsRejected() {
        assertTrue(messagesFor(product("Laptop", "LAP-001", "99999999.99", 3)).isEmpty());
        assertFalse(messagesFor(product("Laptop", "LAP-001", "123456789.00", 3)).isEmpty());
    }

    @Test
    void nameOf100Characters_isAccepted_but101IsRejected() {
        assertTrue(messagesFor(product("a".repeat(100), "LAP-001", "10", 3)).isEmpty());
        assertTrue(messagesFor(product("a".repeat(101), "LAP-001", "10", 3))
                .contains("Name must be at most 100 characters"));
    }

    @Test
    void reorderLevel_zeroIsAccepted_butNegativeIsRejected() {
        assertTrue(messagesFor(product("Laptop", "LAP-001", "10", 0)).isEmpty());
        assertTrue(messagesFor(product("Laptop", "LAP-001", "10", -1))
                .contains("Reorder level cannot be negative"));
    }

    // ---------- StockRequest ----------

    @Test
    void validStockRequest_hasNoViolations() {
        assertTrue(messagesFor(new StockRequest(5, "Delivery")).isEmpty());
    }

    @Test
    void stockRequestWithoutQuantity_isRejected() {
        assertTrue(messagesFor(new StockRequest(null, null)).contains("Quantity is required"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5})
    void zeroOrNegativeQuantity_isRejected(int quantity) {
        assertTrue(messagesFor(new StockRequest(quantity, null))
                .contains("Quantity must be greater than 0"));
    }

    @Test
    void reasonOf101Characters_isRejected() {
        assertTrue(messagesFor(new StockRequest(1, "r".repeat(101)))
                .contains("Reason must be at most 100 characters"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A B", "A<B>", "LAP_001", "é-1"})
    void skuWithOtherCharacters_isRejected(String sku) {
        assertTrue(messagesFor(product("Laptop", sku, "10", 3))
                .contains("SKU may contain only letters, digits and hyphens"));
    }

    @Test
    void skuWithSurroundingSpaces_isAccepted_becauseTheServiceTrimsIt() {
        assertTrue(messagesFor(product("Laptop", "  LAP-001 ", "10", 3)).isEmpty());
    }

    @Test
    void blankSku_reportsOnlyTheRequiredMessage() {
        assertEquals(Set.of("SKU is required"), messagesFor(product("Laptop", "", "10", 3)));
    }
}