package com.shubh.inventory.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)            // 409
public class ProductInUseException extends RuntimeException {
    public ProductInUseException(Integer id) {
        super("Product " + id + " has stock history and cannot be deleted");
    }
}