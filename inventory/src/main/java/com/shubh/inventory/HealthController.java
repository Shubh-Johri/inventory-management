package com.shubh.inventory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {   // Day 18: DI
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/db-check")
    public String dbCheck() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM categories", Integer.class);
        return "Connected. Categories in database: " + count;
    }
}