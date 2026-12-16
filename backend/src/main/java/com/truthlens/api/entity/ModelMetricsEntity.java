package com.truthlens.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "model_metrics")
public class ModelMetricsEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_version", nullable = false, length = 80, unique = true)
    private String modelVersion;

    @Column(nullable = false, length = 80)
    private String algorithm;

    @Column(nullable = false, length = 80)
    private String vectorizer;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evaluation_metrics", nullable = false, columnDefinition = "json")
    private Map<String, Object> evaluationMetrics;

    @Column(name = "dataset_reference", nullable = false, length = 500)
    private String datasetReference;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    protected ModelMetricsEntity() {}

    public Long getId() { return id; }
    public String getModelVersion() { return modelVersion; }
    public String getAlgorithm() { return algorithm; }
    public String getVectorizer() { return vectorizer; }
    public Map<String, Object> getEvaluationMetrics() { return evaluationMetrics; }
    public String getDatasetReference() { return datasetReference; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
}
