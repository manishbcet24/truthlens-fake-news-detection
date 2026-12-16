package com.truthlens.api.controller;

import com.truthlens.api.dto.PredictionDtos.DashboardSummary;
import com.truthlens.api.dto.PredictionDtos.HistoryItem;
import com.truthlens.api.dto.PredictionDtos.PageResponse;
import com.truthlens.api.dto.PredictionDtos.PredictionRequest;
import com.truthlens.api.dto.PredictionDtos.PredictionResponse;
import com.truthlens.api.service.PredictionService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PredictionController {
    private final PredictionService service;

    public PredictionController(PredictionService service) { this.service = service; }

    @PostMapping("/predictions")
    public PredictionResponse analyze(@AuthenticationPrincipal Jwt jwt,
                                      @Valid @RequestBody PredictionRequest request) {
        return service.analyze(userId(jwt), request);
    }

    @GetMapping("/predictions")
    public PageResponse<HistoryItem> history(@AuthenticationPrincipal Jwt jwt,
                                   @RequestParam(required = false) String q,
                                   @RequestParam(required = false) String label,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "10") int size) {
        return service.search(userId(jwt), label, q, page, size);
    }

    @GetMapping("/predictions/{id}")
    public PredictionResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(userId(jwt), id);
    }

    @DeleteMapping("/predictions/{id}")
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(userId(jwt), id);
    }

    @GetMapping("/dashboard/summary")
    public DashboardSummary dashboard(@AuthenticationPrincipal Jwt jwt) {
        return service.dashboard(userId(jwt));
    }

    private static Long userId(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
