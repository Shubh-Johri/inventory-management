package com.shubh.inventory.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(int available, int requested) {
        super("Insufficient stock: " + available + " available, " + requested + " requested");
    }
}