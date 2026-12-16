INSERT INTO model_metrics (
    model_version,
    algorithm,
    vectorizer,
    evaluation_metrics,
    dataset_reference,
    evaluated_at
) VALUES (
    'truthlens-v1-e1342597b196',
    'Logistic Regression',
    'TF-IDF word n-grams (1, 2)',
    JSON_OBJECT(
        'accuracy', 0.9539714868,
        'precision_macro', 0.9555887968,
        'recall_macro', 0.9497398051,
        'f1_macro', 0.9523613941,
        'f1_weighted', 0.9538228445,
        'test_rows', 14730,
        'train_rows', 68740,
        'validation_rows', 14730,
        'confusion_matrix_labels_fake_real', JSON_ARRAY(JSON_ARRAY(5672, 464), JSON_ARRAY(214, 8380)),
        'confidence_calibrated', FALSE
    ),
    'fauxNeuz/RealFakeNews@8deba33; CC BY-NC-SA 4.0; SHA-256 e1342597b1966ef7342136407b2d34f08b4d9fe2f01d0bab167b1cede08a59ee',
    '2026-12-16 13:03:25.717976'
);
