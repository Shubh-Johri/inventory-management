package com.shubh.inventory.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)         // 400
public class InvalidStockRequestException extends RuntimeException {
    public InvalidStockRequestException(String message) {
        super(message);
    }
}