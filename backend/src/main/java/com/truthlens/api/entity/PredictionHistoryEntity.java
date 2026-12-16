package com.truthlens.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "prediction_history")
public class PredictionHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "submitted_text", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String submittedText;

    @Column(name = "text_hash", nullable = false, length = 64, columnDefinition = "CHAR(64)")
    private String textHash;

    @Column(nullable = false, length = 8)
    private String label;

    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(name = "model_version", nullable = false, length = 80)
    private String modelVersion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PredictionHistoryEntity() {}

    public PredictionHistoryEntity(UserEntity user, String submittedText, String textHash,
                                   String label, BigDecimal confidence, String modelVersion) {
        this.user = user;
        this.submittedText = submittedText;
        this.textHash = textHash;
        this.label = label;
        this.confidence = confidence;
        this.modelVersion = modelVersion;
    }

    @PrePersist
    void beforeInsert() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public UserEntity getUser() { return user; }
    public String getSubmittedText() { return submittedText; }
    public String getLabel() { return label; }
    public BigDecimal getConfidence() { return confidence; }
    public String getModelVersion() { return modelVersion; }
    public Instant getCreatedAt() { return createdAt; }
}
