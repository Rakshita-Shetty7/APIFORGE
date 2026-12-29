package com.apiforge.controller;

import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.service.EnvironmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class EnvironmentController {
    private final EnvironmentService environmentService;

    public EnvironmentController(EnvironmentService environmentService) {
        this.environmentService = environmentService;
    }

    @GetMapping("/api/projects/{id}/environments")
    public ResponseEntity<List<EnvironmentDto>> listByProject(@PathVariable Long id) {
        return ResponseEntity.ok(environmentService.listByProject(id));
    }

    @PostMapping("/api/projects/{id}/environments")
    public ResponseEntity<EnvironmentDto> create(@PathVariable Long id, @Valid @RequestBody CreateEnvironmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(environmentService.create(id, req));
    }

    @PutMapping("/api/environments/{id}")
    public ResponseEntity<EnvironmentDto> update(@PathVariable Long id, @Valid @RequestBody UpdateEnvironmentRequest req) {
        return ResponseEntity.ok(environmentService.update(id, req));
    }

    @PatchMapping("/api/environments/{id}/status")
    public ResponseEntity<EnvironmentDto> updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateEnvironmentStatusRequest req) {
        return ResponseEntity.ok(environmentService.updateStatus(id, req));
    }
}
