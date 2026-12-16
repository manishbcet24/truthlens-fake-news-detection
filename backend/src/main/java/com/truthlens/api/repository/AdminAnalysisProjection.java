package com.truthlens.api.repository;

import java.math.BigDecimal;
import java.time.Instant;

public interface AdminAnalysisProjection {
    Long getId();
    String getUserEmail();
    String getLabel();
    BigDecimal getConfidence();
    String getModelVersion();
    Instant getCreatedAt();
}
