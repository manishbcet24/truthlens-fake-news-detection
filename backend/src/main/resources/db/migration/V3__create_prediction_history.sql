CREATE TABLE prediction_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    submitted_text MEDIUMTEXT NOT NULL,
    text_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    label VARCHAR(8) NOT NULL,
    confidence DECIMAL(5,4) NOT NULL,
    model_version VARCHAR(80) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_prediction_history PRIMARY KEY (id),
    CONSTRAINT fk_prediction_history_user FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE,
    CONSTRAINT ck_prediction_history_label CHECK (label IN ('REAL', 'FAKE')),
    CONSTRAINT ck_prediction_history_confidence CHECK (confidence >= 0.0000 AND confidence <= 1.0000),
    INDEX ix_prediction_user_created (user_id, created_at DESC, id DESC),
    INDEX ix_prediction_user_label_created (user_id, label, created_at DESC, id DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
