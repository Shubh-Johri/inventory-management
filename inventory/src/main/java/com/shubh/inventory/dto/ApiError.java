package com.shubh.inventory.dto;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldIssue> fieldErrors
) {
    public record FieldIssue(String field, String message) { }
}