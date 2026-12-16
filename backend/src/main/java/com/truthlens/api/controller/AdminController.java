package com.truthlens.api.controller;

import com.truthlens.api.dto.AdminDtos.AdminAnalysis;
import com.truthlens.api.dto.AdminDtos.AdminSummary;
import com.truthlens.api.dto.AdminDtos.AdminUser;
import com.truthlens.api.dto.AdminDtos.ModelMetrics;
import com.truthlens.api.dto.AdminDtos.AdminTrend;
import com.truthlens.api.dto.AdminDtos.StatusUpdateRequest;
import com.truthlens.api.dto.PredictionDtos.PageResponse;
import com.truthlens.api.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService service;

    public AdminController(AdminService service) { this.service = service; }

    @GetMapping("/summary")
    public AdminSummary summary() { return service.summary(); }

    @GetMapping("/users")
    public PageResponse<AdminUser> users(@RequestParam(required = false) String q,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return service.users(q, page, size);
    }

    @PatchMapping("/users/{id}/status")
    public AdminUser setStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @Valid @RequestBody StatusUpdateRequest request) {
        return service.setStatus(Long.parseLong(jwt.getSubject()), id, request.enabled());
    }

    @GetMapping("/analyses")
    public PageResponse<AdminAnalysis> analyses(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return service.analyses(page, size);
    }

    @GetMapping("/model-metrics")
    public List<ModelMetrics> modelMetrics() { return service.modelMetrics(); }

    @GetMapping("/trends")
    public List<AdminTrend> trends(@RequestParam(defaultValue = "7") int days) { return service.trends(days); }
}
