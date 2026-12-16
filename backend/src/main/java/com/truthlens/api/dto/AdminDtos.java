package com.truthlens.api.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AdminDtos {
    private AdminDtos() {}

    public record AdminSummary(long totalUsers, long totalAnalyses, long fakePredictions,
                               long realPredictions, List<PredictionDtos.LabelCount> resultDistribution) {}
    public record AdminUser(Long id, String fullName, String email, boolean enabled,
                            Set<String> roles, Instant createdAt) {}
    public record StatusUpdateRequest(@NotNull Boolean enabled) {}
    public record AdminAnalysis(Long id, String userEmail, String label, BigDecimal confidence,
                                String modelVersion, Instant createdAt) {}
    public record AdminTrend(String day, long total, long real, long fake) {}
    public record ModelMetrics(Long id, String modelVersion, String algorithm, String vectorizer,
                               Map<String, Object> evaluationMetrics, String datasetReference,
                               Instant evaluatedAt) {}
}
