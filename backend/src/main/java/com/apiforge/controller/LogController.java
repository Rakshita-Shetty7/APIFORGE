package com.apiforge.controller;

import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.EnvironmentType;
import com.apiforge.service.LogService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/logs")
public class LogController {
    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    @GetMapping("/requests")
    public ResponseEntity<PageResponse<UsageLogDto>> getRequests(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) EnvironmentType environmentType,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Integer statusCode,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(logService.getRequestLogs(projectId, environmentType, method, statusCode, search, from, to, page, size));
    }

    @GetMapping("/requests/{id}")
    public ResponseEntity<UsageLogDto> getRequestById(@PathVariable Long id) {
        return ResponseEntity.ok(logService.getRequestLogById(id));
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=apiforge-request-logs.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(logService.exportCsv(projectId));
    }

    @GetMapping("/audit")
    public ResponseEntity<PageResponse<AuditLogDto>> getAuditLogs(
            @RequestParam(required = false) Long projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(logService.getAuditLogs(projectId, page, size));
    }
}
