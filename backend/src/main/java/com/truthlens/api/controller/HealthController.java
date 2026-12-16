package com.truthlens.api.controller;

import com.truthlens.api.service.ReadinessService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/health")
public class HealthController {
    private final ReadinessService readiness;

    public HealthController(ReadinessService readiness) { this.readiness = readiness; }

    @GetMapping("/live")
    public Map<String, String> live() { return Map.of("status", "UP"); }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, String>> ready() {
        boolean database = readiness.databaseReady();
        boolean ml = readiness.mlReady();
        if (database && ml) return ResponseEntity.ok(Map.of("status", "READY"));
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("status", "NOT_READY"));
    }
}
