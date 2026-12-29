package com.apiforge.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/gateway/{projectId}/{environment}")
public class GatewayController {

    private static final List<Map<String, Object>> PRODUCTS = List.of(
            Map.of("id", 101, "sku", "AF-GW-PRO", "name", "API Gateway Pro Plan", "price", 49.00, "currency", "USD", "inStock", true),
            Map.of("id", 102, "sku", "AF-RL-EDGE", "name", "Distributed Rate Limiter Add-on", "price", 19.00, "currency", "USD", "inStock", true),
            Map.of("id", 103, "sku", "AF-OBS-LOG", "name", "Telemetry & Audit Retention", "price", 29.00, "currency", "USD", "inStock", true)
    );

    private static final List<Map<String, Object>> USERS = List.of(
            Map.of("id", 1, "name", "Alice Vance", "tier", "enterprise", "active", true),
            Map.of("id", 2, "name", "Devon Brooks", "tier", "pro", "active", true),
            Map.of("id", 3, "name", "Sora Takahashi", "tier", "starter", "active", true)
    );

    @GetMapping("/products")
    public ResponseEntity<Map<String, Object>> getProducts(
            @PathVariable Long projectId,
            @PathVariable String environment) {
        return ResponseEntity.ok(Map.of(
                "projectId", projectId,
                "environment", environment,
                "count", PRODUCTS.size(),
                "items", PRODUCTS,
                "timestamp", Instant.now().toString()
        ));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<?> getProductById(
            @PathVariable Long projectId,
            @PathVariable String environment,
            @PathVariable Long id) {
        return PRODUCTS.stream()
                .filter(p -> ((Number) p.get("id")).longValue() == id)
                .findFirst()
                .<ResponseEntity<?>>map(p -> ResponseEntity.ok(Map.of(
                        "projectId", projectId,
                        "environment", environment,
                        "item", p,
                        "timestamp", Instant.now().toString()
                )))
                .orElseGet(() -> ResponseEntity.status(404).body(Map.of(
                        "error", "NOT_FOUND",
                        "message", "Product " + id + " not found"
                )));
    }

    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getUsers(
            @PathVariable Long projectId,
            @PathVariable String environment) {
        return ResponseEntity.ok(Map.of(
                "projectId", projectId,
                "environment", environment,
                "count", USERS.size(),
                "users", USERS,
                "timestamp", Instant.now().toString()
        ));
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus(
            @PathVariable Long projectId,
            @PathVariable String environment) {
        return ResponseEntity.ok(Map.of(
                "status", "OPERATIONAL",
                "projectId", projectId,
                "environment", environment,
                "gatewayVersion", "1.0.0",
                "timestamp", Instant.now().toString()
        ));
    }

    @PostMapping("/echo")
    public ResponseEntity<Map<String, Object>> echo(
            @PathVariable Long projectId,
            @PathVariable String environment,
            @RequestBody(required = false) Map<String, Object> payload) {
        return ResponseEntity.ok(Map.of(
                "projectId", projectId,
                "environment", environment,
                "echo", payload != null ? payload : Map.of(),
                "receivedAt", Instant.now().toString()
        ));
    }
}
