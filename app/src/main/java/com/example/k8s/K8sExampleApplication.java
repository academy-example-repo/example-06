package com.example.k8s;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class K8sExampleApplication {
    public static void main(String[] args) {
        SpringApplication.run(K8sExampleApplication.class, args);
    }
}

@RestController
class StatusController {
    private final JdbcTemplate jdbcTemplate;

    StatusController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/")
    String index() {
        Integer result = jdbcTemplate.queryForObject("select 1", Integer.class);
        return "Spring Boot connected to PostgreSQL. queryResult=" + result;
    }
}
