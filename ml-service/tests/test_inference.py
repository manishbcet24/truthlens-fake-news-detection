import json

import joblib
from sklearn.linear_model import LogisticRegression

from app.main import create_app
from training.train import make_pipeline


def configured_client(tmp_path):
    texts = [
        "Verified report from a reputable news organization",
        "Accurate reporting with sourced factual details",
        "Trusted newsroom reports confirmed policy update",
        "Completely fabricated conspiracy hoax unbelievable secret",
        "False rumor with sensational made up claims",
        "Fake story invents impossible scandal and secret plot",
    ]
    labels = ["REAL", "REAL", "REAL", "FAKE", "FAKE", "FAKE"]
    fitted = make_pipeline(LogisticRegression(max_iter=200)).fit(texts, labels)
    classifier_path = tmp_path / "classifier.joblib"
    vectorizer_path = tmp_path / "vectorizer.joblib"
    metadata_path = tmp_path / "metadata.json"
    joblib.dump(fitted.named_steps["classifier"], classifier_path)
    joblib.dump(fitted.named_steps["tfidf"], vectorizer_path)
    metadata_path.write_text(json.dumps({"model_version": "test-trained-v1"}), encoding="utf-8")

    app = create_app(
        {
            "TESTING": True,
            "ML_SERVICE_TOKEN": "unit-test-service-token",
            "CLASSIFIER_ARTIFACT_PATH": str(classifier_path),
            "VECTORIZER_ARTIFACT_PATH": str(vectorizer_path),
            "MODEL_METADATA_PATH": str(metadata_path),
        }
    )
    return app.test_client()


def test_liveness_and_readiness_use_loaded_model(tmp_path):
    client = configured_client(tmp_path)
    assert client.get("/health/live").status_code == 200
    ready = client.get("/health/ready")
    assert ready.status_code == 200
    assert ready.json["modelVersion"] == "test-trained-v1"


def test_prediction_requires_internal_token(tmp_path):
    client = configured_client(tmp_path)
    response = client.post("/internal/v1/predict", json={"text": "A sufficiently long article body."})
    assert response.status_code == 401


def test_prediction_returns_real_classifier_output(tmp_path):
    client = configured_client(tmp_path)
    response = client.post(
        "/internal/v1/predict",
        headers={"X-Internal-Token": "unit-test-service-token"},
        json={"text": "Verified reporting says officials confirmed the sourced policy update today."},
    )
    assert response.status_code == 200
    assert response.json["label"] in {"REAL", "FAKE"}
    assert 0 <= response.json["confidence"] <= 1
    assert response.json["modelVersion"] == "test-trained-v1"


def test_prediction_rejects_out_of_range_text(tmp_path):
    client = configured_client(tmp_path)
    response = client.post(
        "/internal/v1/predict",
        headers={"X-Internal-Token": "unit-test-service-token"},
        json={"text": "x" * 5001},
    )
    assert response.status_code == 422
    assert response.json["error"]["code"] == "TEXT_TOO_LONG"
