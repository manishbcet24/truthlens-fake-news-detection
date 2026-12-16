package com.truthlens.api.service;

import com.truthlens.api.dto.PredictionDtos.DashboardSummary;
import com.truthlens.api.dto.PredictionDtos.HistoryItem;
import com.truthlens.api.dto.PredictionDtos.LabelCount;
import com.truthlens.api.dto.PredictionDtos.PageResponse;
import com.truthlens.api.dto.PredictionDtos.PredictionRequest;
import com.truthlens.api.dto.PredictionDtos.PredictionResponse;
import com.truthlens.api.dto.PredictionDtos.RecentAnalysis;
import com.truthlens.api.entity.ModelMetricsEntity;
import com.truthlens.api.entity.PredictionHistoryEntity;
import com.truthlens.api.entity.UserEntity;
import com.truthlens.api.exception.ApiException;
import com.truthlens.api.repository.ModelMetricsRepository;
import com.truthlens.api.repository.PredictionHistoryRepository;
import com.truthlens.api.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Service
public class PredictionService {
    private static final int PREVIEW_LENGTH = 180;
    private final UserRepository users;
    private final PredictionHistoryRepository history;
    private final ModelMetricsRepository metrics;
    private final MlClient mlClient;

    public PredictionService(UserRepository users, PredictionHistoryRepository history,
                             ModelMetricsRepository metrics, MlClient mlClient) {
        this.users = users;
        this.history = history;
        this.metrics = metrics;
        this.mlClient = mlClient;
    }

    public PredictionResponse analyze(Long userId, PredictionRequest request) {
        UserEntity user = users.findById(userId)
            .filter(UserEntity::isEnabled)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_UNAVAILABLE", "Account is unavailable."));
        String text = request.text().trim();
        if (text.length() < 20 || text.length() > 5000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TEXT_LENGTH", "Text must contain between 20 and 5,000 characters.");
        }
        MlClient.MlPrediction prediction = mlClient.predict(text);
        BigDecimal confidence = prediction.confidence().setScale(4, RoundingMode.HALF_UP);
        PredictionHistoryEntity saved = history.save(new PredictionHistoryEntity(
            user, text, sha256(text), prediction.label(), confidence, prediction.modelVersion()));
        return new PredictionResponse(saved.getId(), saved.getLabel(), saved.getConfidence(),
            saved.getModelVersion(), preview(saved.getSubmittedText()), saved.getCreatedAt());
    }

    public PageResponse<HistoryItem> search(Long userId, String label, String keyword, int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Page must be non-negative and page size must be between 1 and 50.");
        }
        String normalizedLabel = label == null || label.isBlank() ? null : label.trim().toUpperCase(java.util.Locale.ROOT);
        if (normalizedLabel != null && !List.of("REAL", "FAKE").contains(normalizedLabel)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FILTER", "Result filter must be REAL or FAKE.");
        }
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        if (normalizedKeyword != null && normalizedKeyword.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FILTER", "Search term is too long.");
        }
        Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        Page<PredictionHistoryEntity> result = history.searchOwnHistory(
            userId, normalizedLabel, normalizedKeyword, PageRequest.of(page, size, sort));
        return new PageResponse<>(result.getContent().stream().map(this::toHistoryItem).toList(),
            result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    public PredictionResponse get(Long userId, Long predictionId) {
        PredictionHistoryEntity item = history.findByIdAndUser_Id(predictionId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PREDICTION_NOT_FOUND", "Prediction was not found."));
        return new PredictionResponse(item.getId(), item.getLabel(), item.getConfidence(),
            item.getModelVersion(), preview(item.getSubmittedText()), item.getCreatedAt());
    }

    public void delete(Long userId, Long predictionId) {
        PredictionHistoryEntity entity = history.findByIdAndUser_Id(predictionId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PREDICTION_NOT_FOUND", "Prediction was not found."));
        history.delete(entity);
    }

    public DashboardSummary dashboard(Long userId) {
        long real = history.countByUser_IdAndLabel(userId, "REAL");
        long fake = history.countByUser_IdAndLabel(userId, "FAKE");
        List<LabelCount> counts = history.countOwnByLabel(userId).stream()
            .map(row -> new LabelCount((String) row[0], ((Number) row[1]).longValue())).toList();
        List<RecentAnalysis> recent = history.findByUser_IdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(0, 5)).stream()
            .map(item -> new RecentAnalysis(item.getId(), preview(item.getSubmittedText()), item.getLabel(),
                item.getConfidence(), item.getCreatedAt())).toList();
        BigDecimal modelAccuracy = metrics.findAllByOrderByEvaluatedAtDesc().stream()
            .findFirst().map(this::testAccuracy).orElse(null);
        return new DashboardSummary(real + fake, real, fake, counts, recent, modelAccuracy);
    }

    private HistoryItem toHistoryItem(PredictionHistoryEntity item) {
        return new HistoryItem(item.getId(), preview(item.getSubmittedText()), item.getLabel(),
            item.getConfidence(), item.getModelVersion(), item.getCreatedAt());
    }

    private BigDecimal testAccuracy(ModelMetricsEntity metricsEntity) {
        Object value = metricsEntity.getEvaluationMetrics().get("accuracy");
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue()).setScale(4, RoundingMode.HALF_UP);
        return null;
    }

    private static String preview(String text) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.length() <= PREVIEW_LENGTH ? normalized : normalized.substring(0, PREVIEW_LENGTH) + "…";
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }
}
