
package com.medicare.controller;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class DatabaseHealthController {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseHealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/database")
    public Map<String, Object> checkDatabaseConnection() {

        Integer result = jdbcTemplate.queryForObject(
            "SELECT 1", Integer.class
        );

        return Map.of(
            "application", "MediCare",
            "status", "UP",
            "database", "MySQL",
            "connection", result == 1 ? "SUCCESS" : "FAILED"
        );
    }
}
