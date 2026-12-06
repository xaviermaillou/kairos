package com.kairos.controller;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import static com.kairos.config.OpenApiConfiguration.HEALTH_TAG;

@Tag(
    name = HEALTH_TAG,
    description = "Visibilité sur la santé de l'application"
)
@RestController
public class HealthController {

    record HealthDetail(String source, Integer result) {}

    private final JdbcClient jdbcClient;

    public HealthController(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @GetMapping("/api/health")
    public List<HealthDetail> health() {
        Integer result = jdbcClient.sql("SELECT 1")
                .query(Integer.class)
                .single();

        return List.of(
            new HealthDetail(
                "application",
                1
            ),
            new HealthDetail(
                "database",
                result != null && result == 1 ? 1 : 0
            )
        );
    }
}
