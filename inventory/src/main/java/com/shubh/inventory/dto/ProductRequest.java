package com.shubh.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record ProductRequest(

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @NotBlank(message = "SKU is required")
        @Size(max = 30, message = "SKU must be at most 30 characters")
        @Pattern(regexp = "\\s*[A-Za-z0-9-]+\\s*",
                 message = "SKU may contain only letters, digits and hyphens")
        String sku,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0", inclusive = false, message = "Price must be greater than 0")
        @Digits(integer = 8, fraction = 2,
                message = "Price can have at most 8 digits before and 2 after the decimal point")
        BigDecimal price,

        @PositiveOrZero(message = "Reorder level cannot be negative")
        Integer reorderLevel,      // optional: null means "use the default"

        Integer categoryId         // optional
) { }