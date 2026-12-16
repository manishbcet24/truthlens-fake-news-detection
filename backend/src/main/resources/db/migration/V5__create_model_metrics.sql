CREATE TABLE model_metrics (
    id BIGINT NOT NULL AUTO_INCREMENT,
    model_version VARCHAR(80) NOT NULL,
    algorithm VARCHAR(80) NOT NULL,
    vectorizer VARCHAR(80) NOT NULL,
    evaluation_metrics JSON NOT NULL,
    dataset_reference VARCHAR(500) NOT NULL,
    evaluated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_model_metrics PRIMARY KEY (id),
    CONSTRAINT uk_model_metrics_version UNIQUE (model_version),
    INDEX ix_model_metrics_evaluated_at (evaluated_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
