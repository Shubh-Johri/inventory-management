package com.shubh.inventory.exception;

public class InvalidStockRequestException extends RuntimeException {
    public InvalidStockRequestException(String message) {
        super(message);
    }
}