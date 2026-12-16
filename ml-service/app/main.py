"""Flask application factory."""

from __future__ import annotations

import logging
import os

from flask import Flask, jsonify

from app.model_loader import load_model
from app.routes.inference import bp as inference_blueprint


def create_app(overrides: dict | None = None) -> Flask:
    app = Flask(__name__)
    app.config.from_mapping(
        MAX_CONTENT_LENGTH=24_000,
        MAX_NEWS_TEXT_LENGTH=int(os.getenv("MAX_NEWS_TEXT_LENGTH", "5000")),
        MIN_NEWS_TEXT_LENGTH=int(os.getenv("MIN_NEWS_TEXT_LENGTH", "20")),
        ML_SERVICE_TOKEN=os.getenv("ML_SERVICE_TOKEN", ""),
        CLASSIFIER_ARTIFACT_PATH=os.getenv(
            "CLASSIFIER_ARTIFACT_PATH", "artifacts/classifier.joblib"
        ),
        VECTORIZER_ARTIFACT_PATH=os.getenv(
            "VECTORIZER_ARTIFACT_PATH", "artifacts/vectorizer.joblib"
        ),
        MODEL_METADATA_PATH=os.getenv("MODEL_METADATA_PATH", "artifacts/metadata.json"),
    )
    if overrides:
        app.config.update(overrides)

    try:
        app.extensions["model_bundle"] = load_model(
            app.config["CLASSIFIER_ARTIFACT_PATH"],
            app.config["VECTORIZER_ARTIFACT_PATH"],
            app.config["MODEL_METADATA_PATH"],
        )
    except (FileNotFoundError, ValueError, OSError) as error:
        # Do not log submitted content or paths; leave readiness false and fail closed.
        logging.getLogger(__name__).error("Model artifacts could not be loaded (%s).", type(error).__name__)
        app.extensions["model_bundle"] = None

    app.register_blueprint(inference_blueprint)

    @app.errorhandler(413)
    def request_too_large(_error):
        return jsonify({"error": {"code": "REQUEST_TOO_LARGE", "message": "Request body is too large."}}), 413

    return app
