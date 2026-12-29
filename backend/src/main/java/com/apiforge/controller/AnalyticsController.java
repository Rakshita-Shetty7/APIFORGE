package com.apiforge.controller;

import com.apiforge.analytics.AnalyticsService;
import com.apiforge.dto.ManagementDtos.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    public ResponseEntity<OverviewAnalyticsDto> overview(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(analyticsService.getOverview(projectId));
    }

    @GetMapping("/requests")
    public ResponseEntity<List<DailyRequestDto>> requests(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(analyticsService.getRequestsPerDay(projectId));
    }

    @GetMapping("/status-codes")
    public ResponseEntity<List<StatusDistributionDto>> statusCodes(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(analyticsService.getStatusDistribution(projectId));
    }

    @GetMapping("/endpoints")
    public ResponseEntity<List<EndpointStatDto>> endpoints(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(analyticsService.getTopEndpoints(projectId));
    }

    @GetMapping("/environments")
    public ResponseEntity<List<EnvironmentStatDto>> environments(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(analyticsService.getEnvironmentUsage(projectId));
    }
}
