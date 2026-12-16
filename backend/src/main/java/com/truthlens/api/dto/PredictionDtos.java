package com.truthlens.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class PredictionDtos {
    private PredictionDtos() {}

    public record PredictionRequest(@NotBlank @Size(min = 20, max = 5000) String text) {}
    public record PredictionResponse(Long id, String label, BigDecimal confidence,
                                     String modelVersion, String preview, Instant createdAt) {}
    public record HistoryItem(Long id, String preview, String label, BigDecimal confidence,
                              String modelVersion, Instant createdAt) {}
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
    public record LabelCount(String label, long count) {}
    public record RecentAnalysis(Long id, String preview, String label,
                                 BigDecimal confidence, Instant createdAt) {}
    public record DashboardSummary(long totalAnalyses, long realPredictions, long fakePredictions,
                                   List<LabelCount> predictionStatistics,
                                   List<RecentAnalysis> recentActivity,
                                   BigDecimal modelTestAccuracy) {}
}
