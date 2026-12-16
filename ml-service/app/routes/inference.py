"""Private inference API and health endpoints."""

from __future__ import annotations

import hmac

from flask import Blueprint, current_app, jsonify, request

bp = Blueprint("inference", __name__)


@bp.get("/health/live")
def liveness():
    return jsonify({"status": "UP"}), 200


@bp.get("/health/ready")
def readiness():
    model_bundle = current_app.extensions.get("model_bundle")
    if model_bundle is None or not current_app.config.get("ML_SERVICE_TOKEN"):
        return jsonify({"status": "NOT_READY", "reason": "model_unavailable"}), 503
    return jsonify(
        {
            "status": "READY",
            "modelVersion": model_bundle["metadata"]["model_version"],
        }
    ), 200


@bp.post("/internal/v1/predict")
def predict():
    configured_token = current_app.config.get("ML_SERVICE_TOKEN", "")
    supplied_token = request.headers.get("X-Internal-Token", "")
    if not configured_token or not hmac.compare_digest(configured_token, supplied_token):
        return jsonify({"error": {"code": "UNAUTHORIZED", "message": "Service authentication failed."}}), 401

    model_bundle = current_app.extensions.get("model_bundle")
    if model_bundle is None:
        return jsonify({"error": {"code": "MODEL_UNAVAILABLE", "message": "Prediction service is not ready."}}), 503

    payload = request.get_json(silent=True)
    text = payload.get("text") if isinstance(payload, dict) else None
    if not isinstance(text, str):
        return jsonify({"error": {"code": "INVALID_REQUEST", "message": "A text field is required."}}), 400
    text = text.strip()
    if len(text) < current_app.config["MIN_NEWS_TEXT_LENGTH"]:
        return jsonify({"error": {"code": "TEXT_TOO_SHORT", "message": "Text must contain at least 20 characters."}}), 422
    if len(text) > current_app.config["MAX_NEWS_TEXT_LENGTH"]:
        return jsonify({"error": {"code": "TEXT_TOO_LONG", "message": "Text exceeds the 5,000 character limit."}}), 422

    vector = model_bundle["vectorizer"].transform([text])
    classifier = model_bundle["classifier"]
    label = str(classifier.predict(vector)[0])
    probabilities = classifier.predict_proba(vector)[0]
    class_index = list(classifier.classes_).index(label)
    confidence = round(float(probabilities[class_index]), 4)
    return jsonify(
        {
            "label": label,
            "confidence": confidence,
            "modelVersion": model_bundle["metadata"]["model_version"],
        }
    ), 200
