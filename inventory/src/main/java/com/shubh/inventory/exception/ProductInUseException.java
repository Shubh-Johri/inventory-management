package com.shubh.inventory.exception;

public class ProductInUseException extends RuntimeException {
    public ProductInUseException(Integer id) {
        super("Product " + id + " has stock history and cannot be deleted");
    }
}