package com.truthlens.api.service;

import com.truthlens.api.dto.AdminDtos.AdminAnalysis;
import com.truthlens.api.dto.AdminDtos.AdminSummary;
import com.truthlens.api.dto.AdminDtos.AdminUser;
import com.truthlens.api.dto.AdminDtos.ModelMetrics;
import com.truthlens.api.dto.AdminDtos.AdminTrend;
import com.truthlens.api.dto.PredictionDtos.LabelCount;
import com.truthlens.api.dto.PredictionDtos.PageResponse;
import com.truthlens.api.entity.ModelMetricsEntity;
import com.truthlens.api.entity.UserEntity;
import com.truthlens.api.exception.ApiException;
import com.truthlens.api.repository.AdminAnalysisProjection;
import com.truthlens.api.repository.ModelMetricsRepository;
import com.truthlens.api.repository.PredictionHistoryRepository;
import com.truthlens.api.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {
    private final UserRepository users;
    private final PredictionHistoryRepository history;
    private final ModelMetricsRepository metrics;

    public AdminService(UserRepository users, PredictionHistoryRepository history,
                        ModelMetricsRepository metrics) {
        this.users = users;
        this.history = history;
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public AdminSummary summary() {
        List<LabelCount> labels = history.countAllByLabel().stream()
            .map(row -> new LabelCount((String) row[0], ((Number) row[1]).longValue())).toList();
        long fake = labels.stream().filter(row -> "FAKE".equals(row.label())).mapToLong(LabelCount::count).sum();
        long real = labels.stream().filter(row -> "REAL".equals(row.label())).mapToLong(LabelCount::count).sum();
        return new AdminSummary(users.count(), fake + real, fake, real, labels);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUser> users(String query, int page, int size) {
        Page<UserEntity> userPage = users.searchUsers(normalizeQuery(query), pageRequest(page, size, "createdAt"));
        return new PageResponse<>(userPage.getContent().stream().map(user -> new AdminUser(
            user.getId(), user.getFullName(), user.getEmail(), user.isEnabled(),
            user.getRoles().stream().map(role -> role.getName()).collect(java.util.stream.Collectors.toUnmodifiableSet()),
            user.getCreatedAt())).toList(), userPage.getNumber(), userPage.getSize(),
            userPage.getTotalElements(), userPage.getTotalPages());
    }

    @Transactional
    public AdminUser setStatus(Long adminId, Long userId, boolean enabled) {
        if (adminId.equals(userId) && !enabled) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_DISABLE_SELF", "An administrator cannot disable their own account.");
        }
        UserEntity user = users.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found."));
        user.setEnabled(enabled);
        return new AdminUser(user.getId(), user.getFullName(), user.getEmail(), user.isEnabled(),
            user.getRoles().stream().map(role -> role.getName()).collect(java.util.stream.Collectors.toUnmodifiableSet()),
            user.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminAnalysis> analyses(int page, int size) {
        Page<AdminAnalysisProjection> result = history.pageAdminAnalyses(pageRequest(page, size, "createdAt"));
        List<AdminAnalysis> rows = result.getContent().stream().map(row -> new AdminAnalysis(
            row.getId(), row.getUserEmail(), row.getLabel(), row.getConfidence(), row.getModelVersion(), row.getCreatedAt())).toList();
        return new PageResponse<>(rows, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<ModelMetrics> modelMetrics() {
        return metrics.findAllByOrderByEvaluatedAtDesc().stream().map(this::toModelMetrics).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminTrend> trends(int days) {
        if (days < 1 || days > 90) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RANGE", "Trend range must be between 1 and 90 days.");
        }
        return history.countTrendSince(java.time.Instant.now().minus(days, java.time.temporal.ChronoUnit.DAYS))
            .stream().map(row -> new AdminTrend(row[0].toString(), ((Number) row[1]).longValue(),
                ((Number) row[2]).longValue(), ((Number) row[3]).longValue())).toList();
    }

    private ModelMetrics toModelMetrics(ModelMetricsEntity entity) {
        return new ModelMetrics(entity.getId(), entity.getModelVersion(), entity.getAlgorithm(),
            entity.getVectorizer(), entity.getEvaluationMetrics(), entity.getDatasetReference(), entity.getEvaluatedAt());
    }

    private static PageRequest pageRequest(int page, int size, String sortField) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Page must be non-negative and page size must be between 1 and 50.");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Order.desc(sortField), Sort.Order.desc("id")));
    }

    private static String normalizeQuery(String query) {
        if (query == null || query.isBlank()) return null;
        String value = query.trim();
        if (value.length() > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_QUERY", "Search term is too long.");
        return value;
    }
}
