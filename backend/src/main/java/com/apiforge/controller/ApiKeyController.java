package com.apiforge.controller;

import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.service.ApiKeyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ApiKeyController {
    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @GetMapping("/api/projects/{id}/keys")
    public ResponseEntity<List<ApiKeyDto>> listByProject(@PathVariable Long id) {
        return ResponseEntity.ok(apiKeyService.listByProject(id));
    }

    @PostMapping("/api/projects/{id}/keys")
    public ResponseEntity<CreateApiKeyResponse> create(@PathVariable Long id, @Valid @RequestBody CreateApiKeyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(apiKeyService.create(id, req));
    }

    @GetMapping("/api/keys/{id}")
    public ResponseEntity<ApiKeyDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(apiKeyService.getById(id));
    }

    @PostMapping("/api/keys/{id}/rotate")
    public ResponseEntity<CreateApiKeyResponse> rotate(@PathVariable Long id) {
        return ResponseEntity.ok(apiKeyService.rotate(id));
    }

    @PatchMapping("/api/keys/{id}/revoke")
    public ResponseEntity<ApiKeyDto> revoke(@PathVariable Long id) {
        return ResponseEntity.ok(apiKeyService.revoke(id));
    }
}
